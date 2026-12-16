package ar.ricefish.bridge;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.widget.Toast;

/** Launch genuine installed apps or their official store listing; never install or modify packages. */
final class NativeApps {
    static final String PLAY="com.android.vending",SERVICES="com.google.android.gms",MAPS="com.google.android.apps.maps",SPOTIFY="com.spotify.music";
    static boolean enabled(Context context,String pkg){
        try{return context.getPackageManager().getApplicationInfo(pkg,0).enabled;}
        catch(PackageManager.NameNotFoundException|SecurityException e){return false;}
    }
    static boolean present(Context context,String pkg){
        try{context.getPackageManager().getApplicationInfo(pkg,0);return true;}
        catch(PackageManager.NameNotFoundException|SecurityException e){return false;}
    }
    static Intent launchIntent(Context context,String pkg){
        if(!enabled(context,pkg))return null;
        Intent intent=context.getPackageManager().getLaunchIntentForPackage(pkg);
        if(intent==null){
            Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg);
            for(ResolveInfo info:context.getPackageManager().queryIntentActivities(query,0)){
                if(info.activityInfo!=null&&info.activityInfo.exported&&info.activityInfo.enabled&&pkg.equals(info.activityInfo.packageName)){
                    return query.setClassName(pkg,info.activityInfo.name);
                }
            }
        }else if(intent.getComponent()!=null&&pkg.equals(intent.getComponent().getPackageName()))return intent;
        return null;
    }
    static String state(Context c,String pkg){
        if(!present(c,pkg))return "No instalado o no visible";
        if(!enabled(c,pkg))return "Deshabilitado";
        return launchIntent(c,pkg)!=null?"Instalado · acceso disponible":"Instalado · sin acceso directo";
    }
    static boolean open(Activity a,String pkg){
        try{Intent i=launchIntent(a,pkg);if(i!=null){a.startActivity(i);return true;}}catch(ActivityNotFoundException|SecurityException ignored){}
        return false;
    }
    static void store(Activity a,String pkg){
        if(!MAPS.equals(pkg)&&!SPOTIFY.equals(pkg))return;
        try{
            a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("market://details?id="+pkg)).setPackage(PLAY));return;
        }catch(ActivityNotFoundException|SecurityException ignored){}
        Toast.makeText(a,"Abrí Google Play en el reloj o instalá desde play.google.com.",Toast.LENGTH_LONG).show();
    }
    static void info(Activity a,String pkg){
        try{a.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+pkg)));}
        catch(ActivityNotFoundException|SecurityException ignored){Toast.makeText(a,"Ajustes de la app no disponibles",Toast.LENGTH_SHORT).show();}
    }
}
