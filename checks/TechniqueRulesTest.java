package com.igorsusq.galacticlightsabers.combat;
public final class TechniqueRulesTest{
 public static void main(String[] args){
  for(int kind=1;kind<=5;kind++){
   assert TechniqueRules.valid(kind)&&TechniqueRules.duration(kind)>0&&TechniqueRules.cooldown(kind)>TechniqueRules.duration(kind);
   assert TechniqueRules.motion(kind,-1)==0&&TechniqueRules.motion(kind,TechniqueRules.duration(kind))==0;
   assert TechniqueRules.motion(kind,TechniqueRules.duration(kind)*.5F)>.99F;
  }
  assert !TechniqueRules.valid(0)&&!TechniqueRules.valid(6)&&TechniqueRules.canLeap(CombatForm.ATARU)&&!TechniqueRules.canLeap(CombatForm.SORESU);
  for(int cut=1;cut<=12;cut++){
   assert DualBladeRules.offhandLeads(cut)==(cut%2==0);
   assert DualBladeRules.drive(cut,DualBladeRules.offhandLeads(cut))==1;
   assert DualBladeRules.drive(cut,!DualBladeRules.offhandLeads(cut))==(DualBladeRules.cross(cut)?1:.36F);
  }
  var clock=new StrikeClock();assert clock.begin(100,CombatForm.SHII_CHO)>0;
  assert clock.bladeContact(102)&&!clock.bladeContact(120);clock.cancel();assert !clock.bladeContact(102);
  System.out.println("Technique bounds, dual lead/cross rules and strike contact clock OK");
 }
}
