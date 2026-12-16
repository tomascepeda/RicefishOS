package ar.ricefish.bridge;
import android.content.Context;
final class ActivityGoals {
    private final android.content.SharedPreferences p;
    ActivityGoals(Context c){p=c.getSharedPreferences("activity_goals",Context.MODE_PRIVATE);}
    int steps(){return p.getInt("steps",5000);}
    int minutes(){return p.getInt("minutes",30);}
    int workouts(){return p.getInt("workouts",1);}
    void save(int steps,int minutes,int workouts){
        if(!valid(steps,minutes,workouts))throw new IllegalArgumentException("goals");
        p.edit().putInt("steps",steps).putInt("minutes",minutes).putInt("workouts",workouts).apply();
    }
    static boolean valid(int steps,int minutes,int workouts){return steps>=100&&steps<=50000&&minutes>=1&&minutes<=300&&workouts>=1&&workouts<=20;}
}
