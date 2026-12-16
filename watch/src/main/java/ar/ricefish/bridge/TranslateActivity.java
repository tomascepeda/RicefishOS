package ar.ricefish.bridge;
import android.os.Bundle;
import android.content.Intent;
import android.speech.RecognizerIntent;
import android.widget.*;
import com.google.mlkit.nl.translate.*;
import com.google.mlkit.common.model.DownloadConditions;
import java.util.*;

public final class TranslateActivity extends TravelScreen {
    private static final String[] NAMES={"Español","English","Français","Deutsch","Italiano","Português","Hindi","日本語","中文"};
    private static final String[] LANG={"es","en","fr","de","it","pt","hi","ja","zh"};
    private static final String[][] PHRASES={
        {"Hola","Hello","Bonjour","Hallo","Ciao","Olá","नमस्ते","こんにちは","你好"},
        {"Gracias","Thank you","Merci","Danke","Grazie","Obrigado/a","धन्यवाद","ありがとう","谢谢"},
        {"¿Dónde está el baño?","Where is the restroom?","Où sont les toilettes ?","Wo ist die Toilette?","Dov'è il bagno?","Onde fica o banheiro?","शौचालय कहाँ है?","トイレはどこですか？","洗手间在哪里？"},
        {"¿Cuánto cuesta?","How much does it cost?","Combien ça coûte ?","Wie viel kostet das?","Quanto costa?","Quanto custa?","इसकी कीमत कितनी है?","いくらですか？","多少钱？"},
        {"No entiendo","I do not understand","Je ne comprends pas","Ich verstehe nicht","Non capisco","Não entendo","मुझे समझ नहीं आया","わかりません","我不明白"},
        {"Necesito ayuda","I need help","J’ai besoin d’aide","Ich brauche Hilfe","Ho bisogno di aiuto","Preciso de ajuda","मुझे मदद चाहिए","助けが必要です","我需要帮助"},
        {"¿Habla inglés?","Do you speak English?","Parlez-vous anglais ?","Sprechen Sie Englisch?","Parla inglese?","Fala inglês?","क्या आप अंग्रेज़ी बोलते हैं?","英語を話せますか？","你会说英语吗？"}
    };
    private Spinner from,to;private EditText input;private TextView result;private Button translate;private Translator client;private boolean busy,destroyed;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);page("Traductor",true);text("Idioma de origen",12,WatchUi.MUTED);from=choice(NAMES);text("Idioma de destino",12,WatchUi.MUTED);to=choice(NAMES);to.setSelection(1);
        input=field("Texto a traducir",500,1);input.setSingleLine(false);input.setMaxLines(4);
        result=WatchUi.text(this,"—",19,WatchUi.INK);WatchUi.add(body,result);
        translate=WatchUi.action(this,"Traducir",WatchUi.BLUE,this::translate);WatchUi.add(body,translate);
        action("Dictar texto",()->new android.app.AlertDialog.Builder(this).setMessage("El reconocimiento de voz del sistema puede enviar audio a su proveedor. ¿Continuar?").setNegativeButton("Cancelar",null).setPositiveButton("Continuar",(d,w)->dictate()).show());
        text("Frases offline",15,WatchUi.GREEN);
        for(String[] row:PHRASES)action(row[0],()->result.setText(row[to.getSelectedItemPosition()]));
        text("ML Kit · traducción en el dispositivo tras descargar los modelos por Wi-Fi. Cada idioma puede ocupar decenas de MB. No apto para traducciones médicas o legales críticas.",11,WatchUi.MUTED);
    }
    private void translate(){
        if(busy)return;String phrase=value(input);if(phrase.isEmpty())return;
        String a=LANG[from.getSelectedItemPosition()],z=LANG[to.getSelectedItemPosition()];
        if(a.equals(z)){result.setText(phrase);return;}
        if(client!=null)client.close();
        client=Translation.getClient(new TranslatorOptions.Builder().setSourceLanguage(a).setTargetLanguage(z).build());
        busy=true;translate.setEnabled(false);result.setText("Preparando modelo por Wi-Fi…");
        client.downloadModelIfNeeded(new DownloadConditions.Builder().requireWifi().build())
            .addOnSuccessListener(unused->{if(destroyed)return;client.translate(phrase).addOnSuccessListener(v->{if(!destroyed){result.setText(v);done();}}).addOnFailureListener(e->{if(!destroyed){result.setText("No se pudo traducir");done();}});})
            .addOnFailureListener(e->{if(!destroyed){result.setText("Modelo no disponible. Conectá a Wi-Fi o usá las frases offline.");done();}});
    }
    private void done(){busy=false;translate.setEnabled(true);if(client!=null){client.close();client=null;}}
    private void dictate(){
        try{Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,LANG[from.getSelectedItemPosition()]);startActivityForResult(i,19);}catch(android.content.ActivityNotFoundException e){error("Dictado no disponible en este reloj");}
    }
    @Override protected void onActivityResult(int request,int code,Intent data){super.onActivityResult(request,code,data);if(request==19&&code==RESULT_OK&&data!=null){var words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(words!=null&&!words.isEmpty())input.setText(words.get(0));}}
    @Override protected void onDestroy(){destroyed=true;if(client!=null)client.close();super.onDestroy();}
}
