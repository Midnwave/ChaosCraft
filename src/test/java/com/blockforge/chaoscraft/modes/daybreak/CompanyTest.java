package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.modes.daybreak.Company.Member;
import com.blockforge.chaoscraft.modes.daybreak.Company.Rules;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Crowds, campers and sun sickness. */
class CompanyTest {
    private static final Rules RULES = new Rules(3, 6, 5, 4, 14);

    private static Member at(double x, double y, double z) {
        Member member = new Member();
        member.at(x, y, z);
        return member;
    }

    @Test
    void threeTogetherAreFineAndMoreGetHot() {
        List<Member> group = new ArrayList<>(List.of(at(0, 64, 0), at(1, 64, 0), at(2, 64, 1)));
        assertEquals(0, Company.warmth(group.getFirst(), group, RULES));
        group.add(at(0, 64, 2));
        assertEquals(5, Company.warmth(group.getFirst(), group, RULES));
        group.add(at(3, 64, 2));
        assertEquals(10, Company.warmth(group.getFirst(), group, RULES));
        group.add(at(40, 64, 0));
        assertEquals(10, Company.warmth(group.getFirst(), group, RULES), "someone far off does not count");
        assertEquals(0, Company.warmth(group.getLast(), group, RULES), "and is not hot either");
    }

    @Test
    void theSunFindsWhoStaysInOnePlace() {
        Member member = at(100, 64, 100);
        for (int i = 0; i < 89; i++) {
            member.at(100 + i % 5, 64, 100);
            member.stay(1, 8, 90);
            assertFalse(member.found());
        }
        member.stay(1, 8, 90);
        member.stay(1, 8, 90);
        assertTrue(member.found());
        member.at(120, 64, 100);
        member.stay(1, 8, 90);
        assertFalse(member.found(), "moving on helps at once");
    }

    @Test
    void burningTooLongMakesSickAndRestCures() {
        Member member = at(0, 64, 0);
        member.health(3, true, false, 4, 15);
        assertFalse(member.sick());
        member.health(1, true, false, 4, 15);
        assertTrue(member.sick());

        Member friend = at(2, 64, 0);
        List<Member> both = List.of(member, friend);
        assertEquals(14, Company.warmth(friend, both, RULES), "it heats the others");
        assertEquals(0, Company.warmth(member, both, RULES), "but not themselves");
        assertFalse(Company.alone(member, both, RULES.sickReach()));

        for (int i = 0; i < 14; i++) member.health(1, false, true, 4, 15);
        assertTrue(member.sick());
        member.health(1, false, false, 4, 15);
        for (int i = 0; i < 14; i++) member.health(1, false, true, 4, 15);
        assertTrue(member.sick(), "someone came by, so the rest begins again");
        member.health(1, false, true, 4, 15);
        assertFalse(member.sick());
        member.health(1, true, false, 4, 15);
        assertFalse(member.sick(), "and it does not come back with the first spark");
    }
}
