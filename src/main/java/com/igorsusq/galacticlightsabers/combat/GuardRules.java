package com.igorsusq.galacticlightsabers.combat;

final class GuardRules {
    private GuardRules() {}
    static final int BIND_TICKS=16, BIND_COOLDOWN=55;
    static boolean bindRange(double squaredDistance,int a,int b){
        return squaredDistance>=.64 && squaredDistance<=3.1*3.1 && Math.min(a,b)>=15;
    }
    static int pressure(int tick){
        if(tick<3||tick>14)return 0;
        return 12+Math.max(0,20-5*Math.abs(9-tick));
    }
    static int outcome(int energyA,int bonusA,int energyB,int bonusB){
        int difference=(energyA-energyB)/3+bonusA-bonusB;
        return Math.abs(difference)<5?0:Integer.signum(difference);
    }

    // Horizontal 120-degree sector, so looking up/down does not expose a player's front.
    static boolean inFront(float yawDegrees, double dx, double dz) {
        double yaw = Math.toRadians(yawDegrees);
        double length = Math.hypot(dx, dz);
        return length > 1.0e-5 && dz * Math.cos(yaw) - dx * Math.sin(yaw) >= 0.5 * length;
    }

    static boolean canParry(int heldTicks, long tick, Long lastSuccess) {
        return heldTicks >= 0 && heldTicks < 4
                && (lastSuccess == null || tick < lastSuccess || tick - lastSuccess >= 20);
    }

    static int cost(CombatForm form){return form==CombatForm.STAFF?20:form==CombatForm.JAR_KAI?22:25;}
    static boolean canParry(CombatForm form,int heldTicks,long tick,Long lastSuccess){
        int window=form==CombatForm.STAFF?5:form==CombatForm.JAR_KAI?5:4;
        return heldTicks>=0&&heldTicks<window&&(lastSuccess==null||tick<lastSuccess||tick-lastSuccess>=20);
    }

    static double pushStrength(double distance, double alignment) {
        return ForceConeRules.pushStrength(distance,alignment);
    }

    // Extra horizontal impulse: about 1.5–2 blocks on normal terrain.
    // Keep the distance falloff and zero-strength rejection.
    static double boostPush(double base) {
        return base>0 ? base+.30 : 0;
    }

    static int recover(int energy,boolean raised){
        return raised?energy:Math.min(100,energy+4);
    }
    static boolean success(int energy,float roll){return energy>0 || roll<.30F;}
    // NPC parries succeed 1.5x less often than player parries.
    static boolean npcSuccess(int energy,float roll){return energy>0 ? roll<(2F/3F) : roll<.20F;}
    static float reducedDamage(float damage,int energy) {
        return energy>0?0:damage*.8F;
    }
}



