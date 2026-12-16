package ar.ricefish.bridge;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.*;
import android.widget.TextView;

/** White display only; no camera, strobe or persistent brightness change. */
public final class FlashlightActivity extends Activity {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        WindowManager.LayoutParams p=getWindow().getAttributes();p.screenBrightness=1f;getWindow().setAttributes(p);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        TextView view=new TextView(this);view.setBackgroundColor(Color.WHITE);view.setTextColor(Color.BLACK);
        view.setGravity(Gravity.CENTER);view.setText("Tocá para cerrar");view.setTextSize(13);view.setOnClickListener(v->finish());setContentView(view);
    }
    @Override protected void onPause(){getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);super.onPause();finish();}
}
