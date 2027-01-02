package com.igorsusq.galacticlightsabers.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import static com.igorsusq.galacticlightsabers.client.BladeFxMath.Point;

/** Time-based ribbon sampling. Each hand/emitter has its own instance. */
final class TrailHistory {
    record Sample(Point root, Point tip, double time){}
    record Segment(Sample recent,Sample older,int head,int tail){}
    private final ArrayDeque<Sample> samples=new ArrayDeque<>();
    private TrailStyle style;
    void clear(){samples.clear();}
    private static double distanceSquared(Point a,Point b){Point d=a.sub(b);return d.dot(d);}
    List<Segment> update(TrailStyle next,Sample current,boolean paused){
        if(next!=style){clear();style=next;}
        if(next==TrailStyle.OFF){clear();return List.of();}
        Sample last=samples.peekFirst();
        if(last!=null&&(!BladeFxMath.fresh(current.time-last.time,distanceSquared(current.root,last.root))
                ||distanceSquared(current.tip,last.tip)>9))clear();
        while(!samples.isEmpty()&&current.time-samples.getLast().time>next.life)samples.removeLast();
        var strips=new ArrayList<Segment>();
        Sample newer=current;
        for(Sample old:samples){
            double dt=newer.time-old.time;
            if(dt<.025)continue;
            Point delta=newer.tip.sub(newer.root).sub(old.tip.sub(old.root));
            double speed=Math.sqrt(delta.dot(delta))/dt;
            int head=next.alpha(current.time-newer.time,speed),tail=next.alpha(current.time-old.time,speed);
            if(head>2||tail>2)strips.add(new Segment(newer,old,head,tail));
            newer=old;
        }
        if(!paused&&(samples.isEmpty()||current.time-samples.getFirst().time>=.10)){
            samples.addFirst(current);
            while(samples.size()>64)samples.removeLast();
        }
        return strips;
    }
}
