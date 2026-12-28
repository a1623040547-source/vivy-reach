package dev.sample;
import android.app.Activity;
import android.widget.*;
public class Demo extends Activity {
    public void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        ScrollView page=new ScrollView(this);
        page.setPadding(24,120,24,100);
        LinearLayout body=new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        page.addView(body);
        EditText edit=new EditText(this);
        edit.setHint("Color");
        body.addView(edit);
        Button ok=new Button(this);
        ok.setText("Show color");
        body.addView(ok);
        TextView result=new TextView(this);
        result.setText("Ready");
        body.addView(result);
        ok.setOnClickListener(v -> result.setText("Color "+edit.getText()));
        for(int i=1;i<45;i++) {
            TextView line=new TextView(this);
            line.setText("Sample "+i);
            line.setTextSize(26);
            body.addView(line);
        }
        setContentView(page);
    }
}
