package com.igorsusq.galacticlightsabers.combat;

public class ForceSelectionTest {
    public static void main(String[] args){
        for(int s=-5;s<=5;s++)for(int a=-5;a<=15;a++){
            boolean valid=(s==1||s==2)&&(a==1||a==3||a==4||a==5||a==6||a==7||a==8||a==9||a==12||s==1&&a==10||s==2&&(a==2||a==11));
            assert ForceSelection.available(s,a)==valid;
            int resolved=ForceSelection.resolve(s,a);
            assert resolved==0?(s!=1&&s!=2):ForceSelection.available(s,resolved);
        }
        assert ForceSelection.resolve(2,-1)==2; // legacy Sith character
        assert ForceSelection.resolve(1,-1)==1;
        assert ForceSelection.resolve(1,2)==1; // Sith -> Jedi fallback
        assert ForceSelection.resolve(2,1)==1; // Sith can retain push
        assert ForceSelection.fromCommand(ForceSelection.command(1))==1;
        assert ForceSelection.fromCommand(ForceSelection.command(2))==2;
        assert ForceSelection.fromCommand(ForceSelection.command(3))==3;
        assert ForceSelection.resolve(1,3)==3;
        assert ForceSelection.resolve(2,3)==3;
        assert ForceSelection.available(1,ForceSelection.SABER_THROW)&&ForceSelection.available(2,ForceSelection.SABER_THROW);
        assert ForceSelection.command(ForceSelection.SABER_THROW)==ForceSelection.SELECT_SABER_THROW;
        assert ForceSelection.fromCommand(ForceSelection.SELECT_SABER_THROW)==ForceSelection.SABER_THROW;
        for(int id=1;id<=ForceSelection.MAX_ABILITY;id++){
            assert ForceSelection.fromCommand(ForceSelection.command(id))==id;
            assert ForceSelection.available(1,id)==(id!=ForceSelection.LIGHTNING&&id!=ForceSelection.CHOKE);
            assert ForceSelection.available(2,id)==(id!=ForceSelection.HEAL);
            assert ForceSelection.abilityForMode(ForceSelection.mode(id))==id;
            assert ForceSelection.cooldown(id)>=80;
        }
        assert ForceSelection.fromCommand(3)==0;
        assert ForceSelection.fromCommand(ForceSelection.CANCEL)==0;
        assert ForceSelection.resolve(1,ForceSelection.CHOKE)==ForceSelection.PUSH;
        assert ForceSelection.resolve(2,ForceSelection.HEAL)==ForceSelection.PUSH;
        assert ForceSelection.cooldown(ForceSelection.BARRIER)>ForceSelection.BARRIER_TICKS;
        double apex=0;
        for(double vy=ForceSelection.JUMP_VELOCITY;vy>0;vy=(vy-.08)*.98)apex+=vy;
        assert Math.abs(apex-15)<.00001;
        assert ForceSelection.BARRIER_MULTIPLIER==.5F;
        System.out.println("Force selection: 12 abilities, faction exclusivity, cooldowns, packet modes and legacy migration OK");
    }
}

