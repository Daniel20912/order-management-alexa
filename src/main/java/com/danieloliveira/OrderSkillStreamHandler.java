package com.danieloliveira;

import com.amazon.ask.Skill;
import com.amazon.ask.SkillStreamHandler;
import com.amazon.ask.Skills;

public class OrderSkillStreamHandler extends SkillStreamHandler {

    public OrderSkillStreamHandler() {
        super(buildSkill());
    }

    private static Skill buildSkill() {
        return Skills.standard()
                .addRequestHandlers(new LaunchRequestHandler())
                .build();
    }
}
