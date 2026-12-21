package com.giki.exam.evaluation;

import com.giki.exam.exam.Exam;
import com.giki.exam.exam.Question;
import java.util.Map;

/** Marks answers. An interface, so a real AI model or a test double can be plugged in (DIP). */
public interface AnswerEvaluator {

    double scoreAnswer(Question question, String answer);

    default double evaluate(Exam exam, Map<String, String> answers) {
        double total = 0;
        for (Question question : exam.getQuestions()) {
            total += scoreAnswer(question, answers.get(question.id()));
        }
        return total;
    }
}
