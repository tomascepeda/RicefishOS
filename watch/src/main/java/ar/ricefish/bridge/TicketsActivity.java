package ar.ricefish.bridge;
import android.os.Bundle;
import android.content.*;
import android.graphics.*;
import android.widget.*;
import android.view.WindowManager;
import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.json.*;
import java.io.*;
import java.util.*;

public final class TicketsActivity extends TravelScreen {
    private String pendingLabel="";
    private static final String STORE="tickets";
    @Override public void onCreate(Bundle b){super.onCreate(b);if(b!=null)pendingLabel=b.getString("label","");render();}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("label",pendingLabel);}
    private File image(String id){return new File(getFilesDir(),"ticket-"+UUID.fromString(id)+".img");}
    private void render(){
        getWindow().setAttributes(normalBrightness());
        page("Tarjetero",true);EditText label=field("Nombre del pase o reserva",70,1),payload=field("Contenido QR original",1000,1);
        action("Guardar QR",()->{try{String n=value(label),v=payload.getText().toString();if(n.isEmpty()||v.isEmpty())throw new IllegalArgumentException();Bitmap check=qr(v);check.recycle();addRecord(STORE,new JSONObject().put("name",n).put("type","qr").put("data",v),12);render();}catch(Exception e){error("QR inválido o tarjetero lleno");}});
        action("Importar imagen del pase",()->{if(records(STORE).length()>=12){error("Tarjetero lleno");return;}pendingLabel=value(label);if(pendingLabel.isEmpty()){error("Ingresá un nombre");return;}try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),20);}catch(ActivityNotFoundException e){error("Selector de archivos no disponible");}});
        JSONArray rows=records(STORE);for(int i=0;i<rows.length();i++){final int index=i;JSONObject row=rows.optJSONObject(i);if(row==null)continue;action(row.optString("name"),()->show(row));action("Eliminar "+row.optString("name"),()->removeRecord(STORE,index,()->{if("image".equals(row.optString("type")))try{image(row.getString("id")).delete();}catch(Exception ignored){}render();}));}
        text("Hasta 12 pases privados. Importá códigos e imágenes auténticos. No genera pases de abordar a partir de números de vuelo ni admite tarjetas de pago. Algunos lectores exigen el pase original.",11,WatchUi.MUTED);
    }
    private WindowManager.LayoutParams normalBrightness(){WindowManager.LayoutParams p=getWindow().getAttributes();p.screenBrightness=-1f;return p;}
    private static Bitmap qr(String value)throws Exception{
        BitMatrix m=new QRCodeWriter().encode(value,BarcodeFormat.QR_CODE,300,300,Map.of(EncodeHintType.CHARACTER_SET,"UTF-8",EncodeHintType.MARGIN,4));
        Bitmap b=Bitmap.createBitmap(m.getWidth(),m.getHeight(),Bitmap.Config.ARGB_8888);
        int[] pixels=new int[m.getWidth()*m.getHeight()];for(int y=0;y<m.getHeight();y++)for(int x=0;x<m.getWidth();x++)pixels[y*m.getWidth()+x]=m.get(x,y)?Color.BLACK:Color.WHITE;
        b.setPixels(pixels,0,m.getWidth(),0,0,m.getWidth(),m.getHeight());return b;
    }
    private void show(JSONObject row){
        try{Bitmap b="qr".equals(row.getString("type"))?qr(row.getString("data")):BitmapFactory.decodeFile(image(row.getString("id")).getPath());if(b==null)throw new IOException();
            page(row.getString("name"),true);ImageView view=new ImageView(this);view.setImageBitmap(b);view.setScaleType(ImageView.ScaleType.FIT_CENTER);view.setAdjustViewBounds(true);view.setBackgroundColor(Color.WHITE);WatchUi.add(body,view);
            action("Brillo máximo",()->{var p=getWindow().getAttributes();p.screenBrightness=1f;getWindow().setAttributes(p);});action("Volver",this::render);
        }catch(Exception e){error("No se pudo mostrar el pase");}
    }
    @Override protected void onPause(){getWindow().setAttributes(normalBrightness());super.onPause();}
    @Override protected void onActivityResult(int request,int code,Intent data){
        super.onActivityResult(request,code,data);if(request!=20||code!=RESULT_OK||data==null||data.getData()==null)return;
        File f=null;try{
            if(records(STORE).length()>=12||pendingLabel.isEmpty())throw new IOException();String id=UUID.randomUUID().toString();f=image(id);
            try(InputStream in=getContentResolver().openInputStream(data.getData());OutputStream out=new FileOutputStream(f)){if(in==null)throw new IOException();byte[] buf=new byte[8192];int n,total=0;while((n=in.read(buf))!=-1){total+=n;if(total>2*1024*1024)throw new IOException();out.write(buf,0,n);}}
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getPath(),opts);
            if(opts.outWidth<1||opts.outHeight<1||opts.outWidth>2048||opts.outHeight>2048||(long)opts.outWidth*opts.outHeight>4000000)throw new IOException();
            addRecord(STORE,new JSONObject().put("name",pendingLabel).put("type","image").put("id",id),12);f=null;render();
        }catch(Exception e){if(f!=null)f.delete();error("Imagen no válida (máx. 2 MB y 2048 px por lado)");}finally{pendingLabel="";}
    }
}
