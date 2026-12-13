package com.besome.sketch.tools;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.widget.Toolbar;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.io.IOException;

import kellinwood.security.zipsigner.optional.CertCreator;
import kellinwood.security.zipsigner.optional.DistinguishedNameValues;

import a.a.a.CertificateFieldValidator;
import a.a.a.SB;
import a.a.a.VB;
import a.a.a.bB;
import a.a.a.mB;
import a.a.a.wq;
import mod.hey.studios.util.Helper;
import sketchware.next.R;

public class NewKeyStoreActivity extends BaseAppCompatActivity implements OnClickListener {
    private final int validityInYears = 25;
    // letters in any language and case, digits, spaces, dots, dashes and underscores
    private static final String NAME_PATTERN = "^[\\p{L}][\\p{L}0-9 ._-]*$";
    // the country is the two letter code the certificate standard uses, like EG
    private static final String COUNTRY_PATTERN = "^[A-Za-z]{2}$";
    private CertificateFieldValidator organizationValidator;
    private CertificateFieldValidator localityValidator;
    private CertificateFieldValidator stateValidator;
    private CertificateFieldValidator countryValidator;
    private CertificateFieldValidator commonNameValidator;
    private CertificateFieldValidator organizationalUnitValidator;
    private EditText alias;
    private EditText password;
    private EditText passwordConfirm;
    private EditText commonName;
    private EditText organizationalUnit;
    private EditText organization;
    private EditText locality;
    private EditText state;
    private EditText country;
    private VB aliasValidator;
    private SB passwordValidator, passwordConfirmValidator;

    private void showDoneDialog(boolean success, String password, String detail) {
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this);
        dialog.setTitle(Helper.getResString(R.string.myprojects_sign_apk_new_certificate_title_certificate));
        if (success) {
            dialog.setIcon(R.drawable.certificate_96_blue);
            dialog.setMessage(Helper.getResString(R.string.myprojects_sign_apk_dialog_complete_create_certificate));
        } else {
            dialog.setIcon(R.drawable.error_96_yellow);
            String reason = detail == null || detail.trim().isEmpty()
                    ? Helper.getResString(R.string.myprojects_sign_apk_error_no_reason)
                    : detail.trim();
            dialog.setMessage(Helper.getResString(R.string.myprojects_sign_apk_error_failed_create_new_certificate)
                    + "\n\n" + reason);
            // a failure he cannot report is worse than the failure: let him copy the reason
            dialog.setNeutralButton(Helper.getResString(R.string.myprojects_sign_apk_error_copy_details), (v, which) -> {
                android.content.ClipboardManager clipboard =
                        (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText(
                            Helper.getResString(R.string.code_keystore_error), reason + "\n" + buildFingerprint()));
                }
                bB.b(getApplicationContext(),
                        Helper.getResString(R.string.myprojects_sign_apk_error_details_copied), 0).show();
            });
        }

        dialog.setPositiveButton(Helper.getResString(R.string.common_word_close), (v, which) -> {
            if (!mB.a()) {
                v.dismiss();
                if (success) {
                    Intent intent = new Intent();
                    intent.putExtra("pwd", password);
                    setResult(-1, intent);
                    finish();
                } else {
                    finish();
                }
            }
        });
        dialog.show();
    }

    private String describe(Throwable e) {
        StringBuilder text = new StringBuilder();
        Throwable current = e;
        int depth = 0;
        while (current != null && depth < 4) {
            if (depth > 0) text.append("\n");
            text.append(current.getClass().getSimpleName());
            if (current.getMessage() != null && !current.getMessage().trim().isEmpty()) {
                text.append(": ").append(current.getMessage().trim());
            }
            current = current.getCause();
            depth++;
        }
        return text.toString();
    }

    private String buildFingerprint() {
        return "Android " + android.os.Build.VERSION.RELEASE
                + " (API " + android.os.Build.VERSION.SDK_INT + ")"
                + " / " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL
                + " / keystore path: " + wq.j();
    }

    private void save() {
        if (passwordValidator.b() && passwordConfirmValidator.b()) {
            String text = Helper.getText(password);
            if (!text.equals(Helper.getText(passwordConfirm))) {
                bB.b(getApplicationContext(), Helper.getResString(R.string.myprojects_sign_apk_incorrect_password), 0).show();
                password.setText("");
                passwordConfirm.setText("");
                return;
            }

            if (!aliasValidator.b()) return;

            if (!commonNameValidator.b()) return;

            if (!organizationalUnitValidator.b()) return;

            if (!organizationValidator.b()) return;

            if (!localityValidator.b()) return;

            if (!stateValidator.b()) return;

            if (!countryValidator.b()) return;

            try {
                // a.a.a.iI used to build the certificate here, and it corrupted the date it gave
                // the certificate: every digit came out shifted by thirty, so the generator threw
                // "invalid date string" and no certificate could ever be created. The signer's own
                // CertCreator does the same job with real Date objects, so it is used instead.
                File target = new File(wq.j());
                File folder = target.getParentFile();
                if (folder != null && !folder.exists() && !folder.mkdirs()) {
                    throw new IOException("could not create the folder " + folder.getAbsolutePath());
                }
                if (target.exists()) {
                    // an existing signing key is not thrown away silently
                    File backup = new File(folder, target.getName() + ".before-" + System.currentTimeMillis());
                    if (!target.renameTo(backup)) {
                        throw new IOException("could not move the old keystore aside: " + target.getAbsolutePath());
                    }
                }
                DistinguishedNameValues name = new DistinguishedNameValues();
                name.setCommonName(Helper.getText(commonName));
                name.setOrganizationalUnit(Helper.getText(organizationalUnit));
                name.setOrganization(Helper.getText(organization));
                name.setLocality(Helper.getText(locality));
                name.setState(Helper.getText(state));
                name.setCountry(Helper.getText(country));
                // Spongy Castle formats the certificate's dates with the phone's default locale.
                // In Arabic that produces Arabic-Indic digits, which it then fails to read back,
                // so creating a certificate threw "invalid date string" for anyone using the app
                // in Arabic. The dates are formatted in a Latin-digit locale for this call only.
                java.util.Locale previous = java.util.Locale.getDefault();
                try {
                    java.util.Locale.setDefault(java.util.Locale.US);
                    CertCreator.createKeystoreAndKey(target.getAbsolutePath(), text.toCharArray(), "RSA", 2048,
                            Helper.getText(alias), text.toCharArray(), "SHA1withRSA", validityInYears, name);
                } finally {
                    java.util.Locale.setDefault(previous);
                }
                showDoneDialog(true, text, null);
            } catch (Throwable e) {
                // the generator throws everything from file errors to missing crypto classes, and
                // the old dialog swallowed all of it: keep the whole chain and show it
                android.util.Log.e("KeyStore", "certificate creation failed for " + wq.j(), e);
                showDoneDialog(false, null, describe(e));
            }
        }

    }

    @Override
    public void onClick(View v) {
        if (!mB.a()) {
            int id = v.getId();
            if (id == R.id.btn_keystore_cancel) {
                finish();
            } else if (id == R.id.btn_keystore_save) {
                save();
            }
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!super.isStoragePermissionGranted()) {
            finish();
        }

        setContentView(R.layout.keystore_new);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        findViewById(R.id.layout_main_logo).setVisibility(View.GONE);
        getSupportActionBar().setTitle(Helper.getResString(R.string.myprojects_sign_apk_new_certificate_title_new_certificate));
        getSupportActionBar().setSubtitle(getString(R.string.ui_export_path) + wq.D);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowTitleEnabled(true);
        toolbar.setNavigationOnClickListener(Helper.getBackPressedClickListener(this));

        Button var2 = findViewById(R.id.btn_keystore_save);
        var2.setOnClickListener(this);
        var2 = findViewById(R.id.btn_keystore_cancel);
        var2.setOnClickListener(this);
        alias = findViewById(R.id.et_keystore_alias);
        TextInputLayout tilAlias = findViewById(R.id.ti_keystore_alias);
        password = findViewById(R.id.et_keystore_passwd);
        TextInputLayout tilPassword = findViewById(R.id.ti_keystore_passwd);
        passwordConfirm = findViewById(R.id.et_keystore_passwd1);
        TextInputLayout tilPasswordConfirm = findViewById(R.id.ti_keystore_passwd1);
        EditText validity = findViewById(R.id.et_valid_year);
        validity.setText(String.valueOf(validityInYears));
        ((TextView) findViewById(R.id.tv_cert_title)).setText(Helper.getResString(R.string.myprojects_sign_apk_new_certificate_title_certificate));
        commonName = findViewById(R.id.et_dn_cn);
        TextInputLayout tilCommonName = findViewById(R.id.ti_dn_cn);
        organizationalUnit = findViewById(R.id.et_dn_ou);
        TextInputLayout tilOrganizationalUnit = findViewById(R.id.ti_dn_ou);
        organization = findViewById(R.id.et_dn_o);
        TextInputLayout tilOrganization = findViewById(R.id.ti_dn_o);
        locality = findViewById(R.id.et_dn_l);
        TextInputLayout tilLocality = findViewById(R.id.ti_dn_l);
        state = findViewById(R.id.et_dn_st);
        TextInputLayout tilState = findViewById(R.id.ti_dn_st);
        country = findViewById(R.id.et_dn_c);
        TextInputLayout tilCountry = findViewById(R.id.ti_dn_c);


        aliasValidator = new VB(getApplicationContext(), tilAlias);
        passwordValidator = new SB(getApplicationContext(), tilPassword, 4, 32);
        passwordConfirmValidator = new SB(getApplicationContext(), tilPasswordConfirm, 4, 32);
        // a name and a city are written the way the person writes them, so capitals, spaces, dots,
        // dashes and underscores are allowed here; only the alias has to stay a plain identifier
        commonNameValidator = new CertificateFieldValidator(getApplicationContext(), tilCommonName,
                NAME_PATTERN, 1, 64, R.string.invalid_value_rule_certificate_name);
        organizationalUnitValidator = new CertificateFieldValidator(getApplicationContext(), tilOrganizationalUnit,
                NAME_PATTERN, 1, 64, R.string.invalid_value_rule_certificate_name);
        organizationValidator = new CertificateFieldValidator(getApplicationContext(), tilOrganization,
                NAME_PATTERN, 1, 64, R.string.invalid_value_rule_certificate_name);
        localityValidator = new CertificateFieldValidator(getApplicationContext(), tilLocality,
                NAME_PATTERN, 1, 64, R.string.invalid_value_rule_certificate_name);
        stateValidator = new CertificateFieldValidator(getApplicationContext(), tilState,
                NAME_PATTERN, 1, 64, R.string.invalid_value_rule_certificate_name);
        countryValidator = new CertificateFieldValidator(getApplicationContext(), tilCountry,
                COUNTRY_PATTERN, 2, 2, R.string.invalid_value_rule_certificate_country);


        alias.setPrivateImeOptions("defaultInputmode=english;");
        commonName.setPrivateImeOptions("defaultInputmode=english;");
        organizationalUnit.setPrivateImeOptions("defaultInputmode=english;");
        organization.setPrivateImeOptions("defaultInputmode=english;");
        locality.setPrivateImeOptions("defaultInputmode=english;");
        state.setPrivateImeOptions("defaultInputmode=english;");
        country.setPrivateImeOptions("defaultInputmode=english;");
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!super.isStoragePermissionGranted()) {
            finish();
        }
    }
}
