package dev.mmcrextra.integration.dragon;

import cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy;
import java.util.*;

public final class BreathWindowCheck {
    private static int checks;
    private static void ok(boolean value) {
        if (!value) throw new AssertionError("check " + checks);
        ++checks;
    }
    @org.junit.jupiter.api.Test void checkWindow() { main(new String[0]); }
    public static void main(String[] args) {
        var w = new BreathWindow();
        var all = Set.of("fire","ice","lightning","tempest","abyss");
        ok(!RequirementExecutionPolicy.PREFLIGHT_INPUT.recordsStartPayment());
        ok(w.snapshot().isEmpty());
        ok(!w.expire(10,all));
        ok(w.contact("fire",10));
        var snapshot = w.snapshot();
        ok(!w.contact("fire",10));
        ok(!w.snapshot().contains("ice"));
        ok(!w.expire(11, all));
        ok(w.contact("ice",11));
        ok(w.expire(12, all));
        ok(w.snapshot().equals(Set.of("ice")));
        ok(snapshot.equals(Set.of("fire")));
        ok(w.expire(13,all));
        ok(w.snapshot().isEmpty());
        ok(w.contact("tempest",20));
        ok(w.expire(20,Set.of("fire","ice","lightning")));
        ok(w.snapshot().isEmpty());
        ok(w.contact("tempest",22));
        w.clear();
        ok(w.snapshot().isEmpty());

        var random = new Random(2278L);
        var ids = all.stream().sorted().toList();
        Set<String> prev = Set.of();
        for(int t=0;t<12500;t++){
            Set<String> here = new HashSet<>(), allow = new HashSet<>();
            for(String id:ids){
                if(random.nextInt(7)!=0) allow.add(id);
                if(random.nextBoolean() && allow.contains(id)) {
                    w.contact(id, t);
                    here.add(id);
                    if (random.nextBoolean()) ok(!w.contact(id,t));
                }
            }
            w.expire(t,allow);
            var expected=new HashSet<>(here);
            expected.addAll(prev);
            expected.retainAll(allow);
            ok(w.snapshot().equals(expected));
            prev=here;
            if (t%131==0) { w.clear(); prev=Set.of(); }
        }
        System.out.println("BreathWindowCheck: "+checks+" checks, "+ids.size()+" types and 12500 ticks");
    }
}
