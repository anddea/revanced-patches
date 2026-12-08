package app.morphe.extension.music.settings.preference;

import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.reseam.runtime.TextValue;
import app.morphe.extension.music.settings.MiscellaneousSettings;
import static app.morphe.extension.music.utils.ExtendedUtils.getDialogBuilder;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.TableRow;

import java.util.Arrays;

import app.morphe.extension.music.utils.ExtendedUtils;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

@SuppressWarnings("StringOperationCanBeSimplified")
public class ExternalDownloaderPreference {

    private static final TextValue settings = MiscellaneousSettings.externalDownloaderPackageName;
    private static final String[] mEntries = ResourceUtils.getStringArray("revanced_external_downloader_label");
    private static final String[] mEntryValues = ResourceUtils.getStringArray("revanced_external_downloader_package_name");
    private static final String[] mWebsiteEntries = ResourceUtils.getStringArray("revanced_external_downloader_website");
    private static String packageName;
    private static int mClickedDialogEntryIndex;

    private static final TextWatcher textWatcher = new TextWatcher() {
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        public void afterTextChanged(Editable s) {
            packageName = s.toString();
            mClickedDialogEntryIndex = Arrays.asList(mEntryValues).indexOf(packageName);
        }
    };

    @Export
    public static void showDialog(Activity mActivity) {
        packageName = settings.getValue();
        mClickedDialogEntryIndex = Arrays.asList(mEntryValues).indexOf(packageName);

        AlertDialog.Builder builder = getDialogBuilder(mActivity);

        TableLayout table = new TableLayout(mActivity);
        table.setOrientation(LinearLayout.HORIZONTAL);
        table.setPadding(15, 0, 15, 0);

        TableRow row = new TableRow(mActivity);

        EditText mEditText = new EditText(mActivity);
        mEditText.setText(packageName);
        mEditText.addTextChangedListener(textWatcher);
        mEditText.setTextSize(TypedValue.COMPLEX_UNIT_PT, 9);
        mEditText.setLayoutParams(new TableRow.LayoutParams(TableRow.LayoutParams.MATCH_PARENT, TableRow.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(mEditText);

        table.addView(row);
        builder.setView(table);

        builder.setTitle(MusicSettingsStrings.INSTANCE.getRevancedExternalDownloaderDialogTitle());
        builder.setSingleChoiceItems(mEntries, mClickedDialogEntryIndex, (dialog, which) -> {
            mClickedDialogEntryIndex = which;
            mEditText.setText(mEntryValues[which]);
        });
        builder.setPositiveButton(android.R.string.ok, (dialog, which) -> {
            final String packageName = mEditText.getText().toString().trim();
            settings.setValue(packageName);
            checkPackageIsValid(mActivity, packageName);
            dialog.dismiss();
        });
        builder.setNeutralButton(MusicSettingsStrings.INSTANCE.getRevancedSettingsReset(), (dialog, which) -> settings.reset());
        builder.setNegativeButton(android.R.string.cancel, null);

        builder.show();
    }

    private static boolean checkPackageIsValid(Activity mActivity, String packageName) {
        String appName = "";
        String website = "";
        if (mClickedDialogEntryIndex >= 0) {
            appName = mEntries[mClickedDialogEntryIndex].toString();
            website = mWebsiteEntries[mClickedDialogEntryIndex].toString();
        }
        return showToastOrOpenWebsites(mActivity, appName, packageName, website);
    }

    private static boolean showToastOrOpenWebsites(Activity mActivity, String appName, String packageName, String website) {
        if (ExtendedUtils.isPackageEnabled(packageName))
            return true;

        if (website.isEmpty()) {
            Utils.showToastShort(MusicSettingsStrings.INSTANCE.revancedExternalDownloaderNotInstalledWarning(packageName));
            return false;
        }

        getDialogBuilder(mActivity)
                .setTitle(MusicSettingsStrings.INSTANCE.getRevancedExternalDownloaderNotInstalledDialogTitle())
                .setMessage(MusicSettingsStrings.INSTANCE.revancedExternalDownloaderNotInstalledDialogMessage(appName, appName))
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(website));
                    mActivity.startActivity(i);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();

        return false;
    }

    public static boolean checkPackageIsEnabled() {
        final Activity mActivity = Utils.getActivity();
        packageName = settings.getValue().toString();
        mClickedDialogEntryIndex = Arrays.asList(mEntryValues).indexOf(packageName);
        return checkPackageIsValid(mActivity, packageName);
    }
}