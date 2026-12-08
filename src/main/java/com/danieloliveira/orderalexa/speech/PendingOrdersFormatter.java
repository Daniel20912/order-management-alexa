package com.danieloliveira.orderalexa.speech;

import com.danieloliveira.orderalexa.api.dto.OrderDto;
import com.danieloliveira.orderalexa.api.dto.OrderItemDto;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Transforma a lista de pedidos pendentes em uma resposta falada curta e em um cartão detalhado.
 * <p>
 * Ordem da fala (a prioridade é saber de hoje; atrasados ficam por último):
 * total, hoje (nomes, produção e observações), amanhã e próximos dias, atrasados.
 * <p>
 * A classe não depende de relógio nem de rede: a data de "hoje" é um parâmetro,
 * o que a torna fácil de testar.
 */
public class PendingOrdersFormatter {

    private static final String CARD_TITLE = "Pedidos pendentes";
    private static final int MAX_NAMES = 3;
    private static final int MAX_PRODUCTS = 3;
    private static final int MAX_CARD_CHARS = 7500; // limite de segurança para o texto do cartão
    private static final Locale PT_BR = Locale.of("pt", "BR");
    private static final DateTimeFormatter DAY_MONTH = DateTimeFormatter.ofPattern("dd/MM");

    private static LocalDate pickupDate(OrderDto order) {
        return LocalDate.parse(order.getDataRetirada());
    }

    private static List<OrderDto> filterByDate(List<OrderDto> orders, Predicate<LocalDate> condition) {
        return orders.stream().filter(order -> condition.test(pickupDate(order))).toList();
    }

    // ------------------------------------------------------------------ fala

    private static String clientName(OrderDto order) {
        if (order.getCliente() != null && hasText(order.getCliente().getNome())) {
            return order.getCliente().getNome().trim();
        }
        return "um cliente";
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String countText(long count, String singular, String plural) {
        return count + " " + (count == 1 ? singular : plural);
    }

    /**
     * A fala é enviada como SSML (XML). Nomes e produtos são texto livre digitado pela usuária,
     * e um "&" (como em "Pão & Cia") quebraria a resposta, então escapo os caracteres especiais.
     */
    private static String ssml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public PendingOrdersMessage format(List<OrderDto> pending, LocalDate today) {
        if (pending.isEmpty()) {
            return new PendingOrdersMessage(
                    "Você não tem pedidos pendentes. Está tudo em dia.", CARD_TITLE, null);
        }

        LocalDate tomorrow = today.plusDays(1);
        List<OrderDto> sorted = pending.stream()
                .sorted(Comparator.comparing(PendingOrdersFormatter::pickupDate))
                .toList();

        List<OrderDto> overdue = filterByDate(sorted, date -> date.isBefore(today));
        List<OrderDto> forToday = filterByDate(sorted, date -> date.isEqual(today));
        List<OrderDto> forTomorrow = filterByDate(sorted, date -> date.isEqual(tomorrow));
        List<OrderDto> later = filterByDate(sorted, date -> date.isAfter(tomorrow));

        String speech = buildSpeech(sorted.size(), overdue, forToday, forTomorrow, later, today);
        String card = buildCard(overdue, forToday, forTomorrow, later, today);
        return new PendingOrdersMessage(speech, CARD_TITLE, card);
    }

    private String buildSpeech(int total, List<OrderDto> overdue, List<OrderDto> forToday,
                               List<OrderDto> forTomorrow, List<OrderDto> later, LocalDate today) {
        List<String> sentences = new ArrayList<>();

        sentences.add("Você tem " + countText(total, "pedido", "pedidos")
                + (total == 1 ? " pendente." : " pendentes."));

        if (forToday.isEmpty()) {
            sentences.add(total == 1 ? "Ele não é para hoje." : "Nenhum deles é para hoje.");
        } else {
            sentences.add("Para hoje: " + joinNames(forToday) + ".");

            String production = summarizeProduction(forToday);
            if (!production.isEmpty()) {
                sentences.add("Para produzir hoje: " + production + ".");
            }

            long withNotes = forToday.stream().filter(o -> hasText(o.getObservacoes())).count();
            if (withNotes > 0) {
                sentences.add(describeNotes(withNotes, forToday.size()));
            }
        }

        if (!forTomorrow.isEmpty()) {
            sentences.add("Amanhã: " + countText(forTomorrow.size(), "pedido", "pedidos") + ".");
        }
        if (!later.isEmpty()) {
            sentences.add("Nos próximos dias: " + countText(later.size(), "pedido", "pedidos") + ".");
        }

        if (!overdue.isEmpty()) {
            sentences.add(describeOverdue(overdue, today));
        }

        return String.join(" ", sentences);
    }

    // ---------------------------------------------------------------- cartão

    private String describeNotes(long withNotes, int totalToday) {
        if (totalToday == 1) {
            return "Ele tem observação, veja no aplicativo da Alexa.";
        }
        if (withNotes == 1) {
            return "Um deles tem observação, veja no aplicativo da Alexa.";
        }
        return withNotes + " deles têm observações, veja no aplicativo da Alexa.";
    }

    private String describeOverdue(List<OrderDto> overdue, LocalDate today) {
        OrderDto oldest = overdue.get(0); // a lista já está ordenada por data de retirada
        long days = ChronoUnit.DAYS.between(pickupDate(oldest), today);
        String since = days == 1 ? "desde ontem" : "há " + days + " dias";
        String name = ssml(clientName(oldest));

        if (overdue.size() == 1) {
            return "Atenção: 1 pedido está atrasado, o de " + name + ", " + since + ".";
        }
        return "Atenção: " + overdue.size() + " pedidos estão atrasados. O mais antigo é o de "
                + name + ", " + since + ".";
    }

    /**
     * Soma as quantidades por produto nos pedidos de hoje. Os produtos são texto livre,
     * então só normalizo caixa e espaços; "Bolo" e "bolo " contam como o mesmo produto.
     * Não pluralizo nomes para não errar ("pão" vs "pães", "bolo de chocolate"...).
     */
    private String summarizeProduction(List<OrderDto> ordersForToday) {
        Map<String, ProductTotal> totals = new LinkedHashMap<>();

        for (OrderDto order : ordersForToday) {
            for (OrderItemDto item : order.getItens()) {
                if (!hasText(item.getNomeProduto())) {
                    continue;
                }
                String name = item.getNomeProduto().trim().replaceAll("\\s+", " ");
                int quantity = item.getQuantidade() == null ? 0 : item.getQuantidade();
                totals.merge(name.toLowerCase(PT_BR), new ProductTotal(name, quantity),
                        (a, b) -> new ProductTotal(a.name(), a.quantity() + b.quantity()));
            }
        }

        List<ProductTotal> ranked = totals.values().stream()
                .sorted(Comparator.comparingInt(ProductTotal::quantity).reversed()
                        .thenComparing(ProductTotal::name))
                .toList();

        if (ranked.isEmpty()) {
            return "";
        }

        String listed = ranked.stream()
                .limit(MAX_PRODUCTS)
                .map(p -> ssml(p.name()) + ", " + p.quantity())
                .collect(Collectors.joining("; "));

        int remaining = ranked.size() - MAX_PRODUCTS;
        if (remaining > 0) {
            listed += "; e mais " + countText(remaining, "produto", "produtos");
        }
        return listed;
    }

    private String joinNames(List<OrderDto> orders) {
        List<String> names = orders.stream().map(o -> ssml(clientName(o))).toList();

        if (names.size() <= MAX_NAMES) {
            return joinWithAnd(names);
        }
        return String.join(", ", names.subList(0, MAX_NAMES)) + " e mais " + (names.size() - MAX_NAMES);
    }

    private String joinWithAnd(List<String> values) {
        if (values.size() == 1) {
            return values.get(0);
        }
        return String.join(", ", values.subList(0, values.size() - 1))
                + " e " + values.get(values.size() - 1);
    }

    private String buildCard(List<OrderDto> overdue, List<OrderDto> forToday, List<OrderDto> forTomorrow,
                             List<OrderDto> later, LocalDate today) {
        StringBuilder card = new StringBuilder();

        appendGroup(card, "Hoje - " + DAY_MONTH.format(today), forToday, false);
        appendGroup(card, "Amanhã - " + DAY_MONTH.format(today.plusDays(1)), forTomorrow, false);

        Map<LocalDate, List<OrderDto>> laterByDate = later.stream()
                .collect(Collectors.groupingBy(PendingOrdersFormatter::pickupDate, TreeMap::new, Collectors.toList()));
        laterByDate.forEach((date, orders) -> appendGroup(card, dayTitle(date), orders, false));

        appendGroup(card, "Atrasados", overdue, true);

        return truncate(card.toString().trim());
    }

    // --------------------------------------------------------------- helpers

    private void appendGroup(StringBuilder card, String title, List<OrderDto> orders, boolean showDate) {
        if (orders.isEmpty()) {
            return;
        }

        card.append(title).append('\n');
        for (OrderDto order : orders) {
            card.append("• ").append(clientName(order));
            if (showDate) {
                card.append(" (era para ").append(DAY_MONTH.format(pickupDate(order))).append(')');
            }
            if (order.getValorTotal() != null) {
                card.append(" - ").append(formatMoney(order.getValorTotal()));
            }
            card.append('\n');

            String items = itemsText(order);
            if (!items.isEmpty()) {
                card.append("   ").append(items).append('\n');
            }
            if (hasText(order.getObservacoes())) {
                card.append("   Obs: ").append(order.getObservacoes().trim()).append('\n');
            }
        }
        card.append('\n');
    }

    private String itemsText(OrderDto order) {
        return order.getItens().stream()
                .filter(item -> hasText(item.getNomeProduto()))
                .map(item -> (item.getQuantidade() == null ? "" : item.getQuantidade() + "x ")
                        + item.getNomeProduto().trim())
                .collect(Collectors.joining(", "));
    }

    private String dayTitle(LocalDate date) {
        String weekday = date.getDayOfWeek().getDisplayName(TextStyle.FULL, PT_BR);
        String capitalized = Character.toUpperCase(weekday.charAt(0)) + weekday.substring(1);
        return capitalized + " - " + DAY_MONTH.format(date);
    }

    private String formatMoney(BigDecimal value) {
        return NumberFormat.getCurrencyInstance(PT_BR).format(value);
    }

    private String truncate(String text) {
        if (text.length() <= MAX_CARD_CHARS) {
            return text;
        }
        return text.substring(0, MAX_CARD_CHARS - 1).trim() + "…";
    }

    private record ProductTotal(String name, int quantity) {
    }
}