package com.yantu.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yantu.ai.vo.AiStructuredCard;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AiStructuredOutputParserTest {
    @Test
    void parsesPlanDraftJsonBlock() {
        AiStructuredOutputParser parser = new AiStructuredOutputParser(new ObjectMapper());
        String text = """
                建议如下。
                ```json
                {"type":"PLAN_DRAFT","advice":"数学优先","plans":[{"title":"数学强化","subject":"数学","dailyTargetMinutes":90,"remark":"高数"}]}
                ```
                """;

        List<AiStructuredCard> cards = parser.parse(text);

        assertThat(cards).hasSize(1);
        assertThat(cards.get(0).type()).isEqualTo("PLAN_DRAFT");
        assertThat(cards.get(0).missingFields()).isEmpty();
    }

    @Test
    void parsesWrongQuestionDraftJsonBlock() {
        AiStructuredOutputParser parser = new AiStructuredOutputParser(new ObjectMapper());
        String text = """
                ```json
                {"type":"WRONG_QUESTION_DRAFT","question":{"subject":"数学","title":"极限题","content":"题干","difficulty":"MEDIUM"}}
                ```
                """;

        List<AiStructuredCard> cards = parser.parse(text);

        assertThat(cards).hasSize(1);
        assertThat(cards.get(0).type()).isEqualTo("WRONG_QUESTION_DRAFT");
    }

    @Test
    void returnsEmptyCardsForInvalidJson() {
        AiStructuredOutputParser parser = new AiStructuredOutputParser(new ObjectMapper());

        assertThat(parser.parse("普通回复")).isEmpty();
    }
}
