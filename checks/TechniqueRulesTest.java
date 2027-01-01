package com.igorsusq.galacticlightsabers.combat;
public final class TechniqueRulesTest{
 public static void main(String[] args){
  for(int kind=1;kind<=5;kind++){
   assert TechniqueRules.valid(kind)&&TechniqueRules.duration(kind)>0&&TechniqueRules.cooldown(kind)>TechniqueRules.duration(kind);
   assert TechniqueRules.motion(kind,-1)==0&&TechniqueRules.motion(kind,TechniqueRules.duration(kind))==0;
   assert TechniqueRules.motion(kind,TechniqueRules.duration(kind)*.5F)>.99F;
  }
  assert !TechniqueRules.valid(0)&&!TechniqueRules.valid(6)&&TechniqueRules.canLeap(CombatForm.ATARU)&&!TechniqueRules.canLeap(CombatForm.SORESU);
  for(double step:new double[]{0,.01,.25,1,16}){
   double scaled=step*TechniqueRules.attackScale(step);
   assert scaled>=0 && scaled<=.012001 && scaled<=step*.035001;
  }
  assert TechniqueRules.attackScale(.1)==.035;
  assert TechniqueRules.riposteWindow(0)&&TechniqueRules.riposteWindow(13);
  assert !TechniqueRules.riposteWindow(-1)&&!TechniqueRules.riposteWindow(14);
  for(var form:CombatForm.values()){
   assert TechniqueRules.specialCost(form,true)<TechniqueRules.specialCost(form,false);
   assert TechniqueRules.specialCooldown(form,true)>14;
   assert TechniqueRules.specialCooldown(form,false)>TechniqueRules.specialCooldown(form,true);
  }
  assert !TechniqueRules.valid(TechniqueRules.SPECIAL);
  var roll=new TechniqueRules.EvadeInput();
  assert roll.tick(true,true,false,false,true,false)==TechniqueRules.FORWARD;
  assert roll.tick(true,false,false,false,true,false)==0;
  int aimed=0;
  for(int i=0;i<10000;i++)if(TechniqueRules.aimedReflection(i/10000F))aimed++;
  assert aimed==7000;
  assert TechniqueRules.bindPressure(35,100,0,30,0)==36;
  assert TechniqueRules.bindPressure(-35,0,100,0,30)==-36;
  assert TechniqueRules.bindPressure(0,100,100,0,0)==0;
  for(int a=0;a<=100;a++)for(int b=0;b<=100;b++)
    assert TechniqueRules.bindPressure(0,a,b,0,0)==-TechniqueRules.bindPressure(0,b,a,0,0);
  var input=new TechniqueRules.EvadeInput();
  assert input.tick(true,true,true,false,false,false)==TechniqueRules.LEFT;
  assert input.tick(true,false,true,false,false,false)==0;
  input.reset();
  assert input.tick(true,true,false,false,false,false)==0;
  assert input.tick(true,false,true,false,false,false)==TechniqueRules.LEFT;
  input.reset();
  assert input.tick(true,true,false,false,false,false)==0;
  assert input.tick(false,false,false,false,false,false)==0;
  assert input.tick(false,false,false,true,false,false)==TechniqueRules.RIGHT;
  input.reset();
  for(int t=0;t<3;t++)assert input.tick(true,t==0,false,false,false,false)==0;
  assert input.tick(true,false,false,false,false,false)==TechniqueRules.BACK;
  assert input.tick(true,false,false,false,false,false)==0;
  input.reset();
  assert input.tick(true,true,false,false,true,true)==TechniqueRules.LEAP;
  for(int kind=2;kind<=5;kind++){
   double previous=0,total=0;
   for(int t=0;t<=TechniqueRules.duration(kind);t++){
    double speed=TechniqueRules.speed(kind,t);
    assert speed>=0&&speed<=(kind==TechniqueRules.LEAP?.611:.31)&&Math.abs(speed-previous)<(kind==TechniqueRules.LEAP?.27:.08);
    previous=speed;total+=speed;
   }
   assert previous==0;
   assert kind==TechniqueRules.LEAP?total>4&&total<8:total>1&&total<3;
   if(kind==TechniqueRules.LEAP){
    assert TechniqueRules.speed(kind,3)>.50&&TechniqueRules.leapLift()>.6;
    assert TechniqueRules.leapTuck(0)==0&&TechniqueRules.leapTuck(7)>.9&&TechniqueRules.leapTuck(18)==0;
    assert TechniqueRules.leapLanding(0)==0&&TechniqueRules.leapLanding(15.3F)>.95&&TechniqueRules.leapLanding(18)==0;
   }
  }
  for(int cut=1;cut<=12;cut++){
   assert DualBladeRules.offhandLeads(cut)==(cut%2==0);
   assert DualBladeRules.drive(cut,DualBladeRules.offhandLeads(cut))==1;
   assert DualBladeRules.drive(cut,!DualBladeRules.offhandLeads(cut))==(DualBladeRules.cross(cut)?1:.36F);
  }
  assert TechniqueRules.valid(TechniqueRules.FLIP)&&TechniqueRules.isLeap(TechniqueRules.FLIP);
  assert TechniqueRules.cost(TechniqueRules.FLIP)>TechniqueRules.cost(TechniqueRules.LEAP);
  float oldAngle=0;
  for(float t=0;t<=18;t+=.25F){
   float angle=TechniqueRules.flipAngle(t);
   assert angle>=oldAngle&&angle<=360&&angle-oldAngle<14;
   oldAngle=angle;
  }
  assert TechniqueRules.flipAngle(0)==0&&TechniqueRules.flipAngle(18)==360;
  for(int i=0;i<18;i++){
   assert TechniqueRules.aerialWindow(TechniqueRules.LEAP,i)==(i>=3&&i<=10);
   assert !TechniqueRules.aerialWindow(TechniqueRules.FLIP,i);
  }
  for(int t=0;t<=40;t++){
   assert TechniqueRules.landingWindow(TechniqueRules.FLIP,t)==(t>=18&&t<=25);
   assert !TechniqueRules.landingWindow(TechniqueRules.LEAP,t);
  }
  var landing=new StrikeClock();
  assert landing.beginLanding(500)==7&&landing.beginLanding(501)==0;
  assert !landing.consume(501)&&landing.consume(500+CombatForm.ATARU.impact(7))&&!landing.consume(510);
  var aerial=new StrikeClock();
  assert aerial.beginAerial(100)==3&&aerial.beginAerial(101)==0;
  assert !aerial.consume(100)&&aerial.consume(100+CombatForm.ATARU.impact(3));
  assert !aerial.consume(110);
  var clock=new StrikeClock();assert clock.begin(100,CombatForm.SHII_CHO)>0;
  assert clock.bladeContact(102)&&!clock.bladeContact(120);clock.cancel();assert !clock.bladeContact(102);
  System.out.println("Technique bounds, dual lead/cross rules and strike contact clock OK");
 }
}
