package vn.local.sleepspot.core;

import static vn.local.sleepspot.Check.*;

import java.util.Random;

public class SumTest {
    public void alwaysFourChoicesWithTheRightAnswerAmongThem() {
        for (int seed = 0; seed < 5000; seed++) {
            Sum s = new Sum(new Random(seed));
            same(4, s.choices.size());
            yes(s.choices.contains(s.answer));
            yes(s.choices.first() > 0);
            String[] p = s.question.split(" ");          // a × b + c = ?
            same(s.answer, Integer.parseInt(p[0]) * Integer.parseInt(p[2]) + Integer.parseInt(p[4]));
        }
    }
}
