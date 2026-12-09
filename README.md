# Order Management Alexa

Aplicação serverless desenvolvida em Java 21 para integrar o
sistema [Order Management](https://github.com/Daniel20912/order-management) à Amazon Alexa.

A skill permite consultar pedidos pendentes por comandos de voz. A aplicação busca os pedidos na API REST do Order
Management, organiza as informações e retorna uma resposta falada, além de um cartão informativo no aplicativo Alexa.

## Funcionalidades

- Consulta de pedidos com status `PENDENTE`.
- Identificação de pedidos previstos para hoje e amanhã.
- Identificação de pedidos atrasados, com destaque para o mais antigo.
- Agrupamento dos pedidos dos próximos dias.
- Consolidação das quantidades de produtos que precisam ser preparados.
- Apresentação de informações dos clientes e dos pedidos.
- Exibição de um cartão informativo no aplicativo Alexa.
- Tratamento de falhas durante a comunicação com a API.

## Arquitetura

A aplicação atua como uma camada de integração entre a Alexa e o backend do Order Management.

```mermaid
flowchart TD
    A[Usuária faz uma solicitação à Alexa] --> B[AWS Lambda]
    B --> C[PendingOrdersIntentHandler]
    C --> D[OrderApiClient]
    D --> E[Order Management REST API]
    E --> D
    D --> F[PendingOrdersFormatter]
    F --> G[Resposta falada e cartão]
    G --> H[Alexa]
```

### Fluxo de execução

1. A usuária faz uma solicitação por voz à Alexa.
2. A Alexa encaminha a requisição para a função AWS Lambda.
3. O handler identifica a intenção `PendingOrdersIntent`.
4. O `OrderApiClient` consulta a API REST do Order Management.
5. A resposta JSON é desserializada em objetos Java utilizando Jackson.
6. O `PendingOrdersFormatter` organiza os pedidos e prepara as informações para apresentação.
7. A Lambda retorna a resposta falada e, quando disponível, um cartão informativo à Alexa.

## Organização do projeto

```text
src/
└── main/
    └── java/
        └── com/danieloliveira/orderalexa/
            ├── api/
            │   ├── ApiException.java
            │   ├── OrderApiClient.java
            │   └── dto/
            │       ├── ClientDto.java
            │       ├── OrderDto.java
            │       └── OrderItemDto.java
            │
            ├── handlers/
            │   ├── OrderSkillStreamHandler.java
            │   ├── PendingOrdersIntentHandler.java
            │   ├── LaunchRequestHandler.java
            │   ├── HelpIntentHandler.java
            │   ├── CancelAndStopIntentHandler.java
            │   ├── FallbackIntentHandler.java
            │   ├── SessionEndedRequestHandler.java
            │   └── ErrorHandler.java
            │
            └── speech/
                ├── PendingOrdersFormatter.java
                └── PendingOrdersMessage.java
```

### Responsabilidades dos componentes

| Componente                   | Responsabilidade                                                     |
|------------------------------|----------------------------------------------------------------------|
| `OrderApiClient`             | Realiza a comunicação HTTP com a API de pedidos.                     |
| `api.dto`                    | Representa os dados recebidos da API.                                |
| `PendingOrdersIntentHandler` | Coordena a consulta dos pedidos e a construção da resposta da Alexa. |
| `PendingOrdersFormatter`     | Organiza os pedidos e formata as informações para a resposta.        |
| `PendingOrdersMessage`       | Transporta o conteúdo da resposta falada e do cartão.                |
| `OrderSkillStreamHandler`    | Inicializa a skill e registra os handlers.                           |
| Demais handlers              | Tratam os eventos de abertura, ajuda, encerramento e erros.          |

## Tecnologias utilizadas

- **Java 21** — linguagem de desenvolvimento.
- **Maven** — gerenciamento de dependências e build.
- **Alexa Skills Kit SDK for Java 2** — integração com a Alexa.
- **AWS Lambda** — execução serverless da aplicação.
- **Java HttpClient** — comunicação HTTP com o backend.
- **Jackson** — desserialização das respostas JSON.

## Integração com o Order Management

A skill consulta os pedidos pendentes por meio do endpoint:

```http
GET /order/status?status=PENDENTE
```

A URL base da API é definida pela variável de ambiente `API_BASE_URL`.

A aplicação utiliza o `HttpClient` nativo do Java, com timeout de 2 segundos para conexão e 4 segundos para requisição.
Esses limites ajudam a controlar o tempo gasto na comunicação com o backend durante uma invocação da skill.

A desserialização é realizada com Jackson, utilizando DTOs específicos para representar pedidos, clientes e itens.
Campos adicionais presentes na resposta da API são ignorados durante a desserialização.

## Organização das respostas

O `PendingOrdersFormatter` concentra a lógica de organização das informações recebidas da API.

As respostas consideram:

- **Pedidos de hoje:** apresenta informações das encomendas previstas para o dia e consolida os produtos que precisam
  ser preparados.
- **Pedidos de amanhã:** informa as encomendas previstas para o dia seguinte.
- **Próximos dias:** agrupa as encomendas por data.
- **Pedidos atrasados:** identifica os pedidos cuja data de retirada já passou e destaca o mais antigo.

A resposta falada prioriza as informações mais relevantes para uma consulta rápida. O cartão exibido no aplicativo Alexa
complementa a resposta com informações adicionais dos pedidos.

As datas são interpretadas considerando o fuso horário `America/Sao_Paulo`, evitando divergências na identificação do
dia atual devido ao ambiente UTC utilizado pela AWS Lambda.

## Configuração e implantação

### Pré-requisitos

- JDK 21.
- Maven.
- Conta AWS com acesso ao AWS Lambda.
- Uma Alexa Skill configurada no Amazon Developer Console.
- API do Order Management implantada e acessível pela internet.

### 1. Configurar a variável de ambiente

Na configuração da função Lambda, adicione:

| Variável       | Descrição                            |
|----------------|--------------------------------------|
| `API_BASE_URL` | URL base da API do Order Management. |

Exemplo:

```text
API_BASE_URL=https://seu-dominio.com
```

Informe a URL raiz da API, sem acrescentar o caminho `/order/status`.

### 2. Gerar o pacote da aplicação

Na raiz do projeto, execute:

```bash
mvn clean package
```

O Maven compila a aplicação e gera um JAR com as dependências necessárias para execução na Lambda, utilizando o Maven
Shade Plugin.

O artefato será gerado em:

```text
target/order-management-alexa.jar
```

### 3. Configurar a AWS Lambda

Crie uma função Lambda com as seguintes configurações:

| Configuração         | Valor                                                            |
|----------------------|------------------------------------------------------------------|
| Runtime              | Java 21                                                          |
| Handler              | `com.danieloliveira.orderalexa.handlers.OrderSkillStreamHandler` |
| Variável de ambiente | `API_BASE_URL`                                                   |

Faça o upload do arquivo `target/order-management-alexa.jar` como pacote de implantação da função.

### 4. Vincular a função à Alexa Skill

No Amazon Developer Console, configure a Alexa Skill para utilizar a função Lambda como endpoint de execução.

O modelo de interação da skill deve conter a intenção `PendingOrdersIntent`, reconhecida pelo handler correspondente na
aplicação.

## Tratamento de erros e logs

A aplicação possui um handler global para exceções, responsável por tratar erros durante o processamento das requisições
da Alexa e retornar uma resposta adequada à usuária.

O `OrderApiClient` trata falhas de comunicação, interrupções e respostas HTTP diferentes de `200`, encapsulando esses
problemas em `ApiException`.

Também são registrados logs de diagnóstico relacionados ao tempo de consulta à API, desserialização do JSON, formatação
e processamento total da requisição. Esses registros podem ser consultados no Amazon CloudWatch.

## Projeto relacionado

Este repositório faz parte do ecossistema **Order Management**, desenvolvido para auxiliar no gerenciamento de
encomendas de um pequeno negócio.

- [Order Management — Backend REST](https://github.com/Daniel20912/order-management)
- [Order Management Alexa — Integração por voz](https://github.com/Daniel20912/order-management-alexa)

---

Desenvolvido como projeto de portfólio e aprendizado em desenvolvimento Java, integração de APIs REST e computação
serverless com AWS Lambda.
