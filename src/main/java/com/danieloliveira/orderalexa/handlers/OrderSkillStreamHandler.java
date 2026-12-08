package com.danieloliveira.orderalexa.handlers;

import com.amazon.ask.Skill;
import com.amazon.ask.SkillStreamHandler;
import com.amazon.ask.Skills;
import com.danieloliveira.orderalexa.api.OrderApiClient;
import com.danieloliveira.orderalexa.speech.PendingOrdersFormatter;

public class OrderSkillStreamHandler extends SkillStreamHandler {

    public OrderSkillStreamHandler() {
        super(buildSkill());
    }

    private static Skill buildSkill() {
        // Criados uma única vez, na inicialização do ambiente, e reaproveitados nas chamadas seguintes.
        OrderApiClient apiClient = new OrderApiClient();
        PendingOrdersFormatter formatter = new PendingOrdersFormatter();

        return Skills.standard()
                .addRequestHandlers(
                        new LaunchRequestHandler(),
                        new PendingOrdersIntentHandler(apiClient, formatter),
                        new HelpIntentHandler(),
                        new CancelAndStopIntentHandler(),
                        new FallbackIntentHandler(),
                        new SessionEndedRequestHandler())
                .addExceptionHandler(new ErrorHandler())
                .build();
    }
}
