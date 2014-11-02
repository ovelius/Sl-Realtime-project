package se.poochoo;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

public class HelpAboutActivity extends Activity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // The activity is being created.
        setContentView(R.layout.activity_help_about);

        setContentView(R.layout.activity_help_about);
        PackageInfo pInfo = null;
        try {
            pInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            String version = pInfo.versionName;
            int versionNumber = pInfo.versionCode;
            TextView versionText = (TextView)findViewById(R.id.versionName);
            versionText.setText(versionNumber + " " + version);
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }
    }

    public void privacyPolicyButtonClicked (View view){
        internetIntent(getString(R.string.privacyPolicyUrl));
    }

    public void transpublic46GitHubButtonClicked (View view){
        internetIntent(getString(R.string.transpublic46GitHubUrl));
    }

    public void communityButtonClicked (View view){
        internetIntent(getString(R.string.communityUrl));
    }

    private void internetIntent(String url){
        Intent policyIntent = new Intent(Intent.ACTION_VIEW);
        policyIntent.setData(Uri.parse(url));
        startActivity(policyIntent);
    }

}
