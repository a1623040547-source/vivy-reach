package dev.sample;
import android.app.Activity;
import android.widget.*;
public class Demo extends Activity {
    public void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        if(getPackageName().equals("dev.sample.slate"))
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView page=new ScrollView(this);
        page.setOnApplyWindowInsetsListener((view,insets) -> {
            android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
            view.setPadding(24,bars.top+24,24,bars.bottom+100);
            return insets;
        });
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
