package mod.hilal.saif.blocks;

import mod.hey.studios.util.Helper;
import androidx.annotation.ColorInt;

import com.besome.sketch.editor.LogicEditorActivity;

import java.util.ArrayList;
import java.util.HashMap;

import mod.hilal.saif.activities.tools.ConfigActivity;
import sketchware.next.R;
import sketchware.plus.blocks.ExtraBlocks;
import sketchware.plus.utility.ThemeUtils;

public class BlocksHandler {

    public static void builtInBlocks(ArrayList<HashMap<String, Object>> arrayList) {
        ExtraBlocks.extraBlocks(arrayList);

        HashMap<String, Object> hashMap = new HashMap<>();
        hashMap.put("name", "CommandBlockJava");
        hashMap.put("type", "c");
        hashMap.put("typeName", "");
        hashMap.put(
                "code",
                "/*-JX4UA2y_f1OckjjvxWI.bQwRei-sLEsBmds7ArsRfi0xSFEP3Php97kjdMCs5ed\n"
                        + ">[%1$s]\n"
                        + ">%2$s\n"
                        + ">%3$s\n"
                        + ">%4$s\n"
                        + ">%5$s\n"
                        + "%6$s\n"
                        + "BpWI8U4flOpx8Ke66QTlZYBA_NEusQ7BN-D0wvZs7ArsRfi0.EP3Php97kjdMCs*/");
        hashMap.put("color", "#493F5A");
        hashMap.put("palette", "0");
        hashMap.put(
                "spec",
                Helper.getResString(R.string.ui_spec_java_command_block_reference_s_distance_d_fronte)
                        + " %m.Command %c");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "CommandBlockXML");
        hashMap.put("type", "c");
        hashMap.put("typeName", "");
        hashMap.put(
                "code",
                "/*AXAVajPNTpbJjsz-NGVTp08YDzfI-04kA7ZsuCl4GHqTQQiuWL45sV6Vf4gwK\n"
                        + ">[%1$s]\n"
                        + ">%2$s\n"
                        + ">%3$s\n"
                        + ">%4$s\n"
                        + ">%5$s\n"
                        + ">%6$s\n"
                        + "%7$s\n"
                        + "Ui5_PNTJb21WO6OuGwQ3psk3su1LIvyXo_OAol-kVQBC5jtN_DcPLaRCJ0yXp*/");
        hashMap.put("color", "#493F5A");
        hashMap.put("palette", "0");
        hashMap.put(
                "spec",
                Helper.getResString(R.string.ui_spec_xml_command_block_reference_s_distance_d_fronten)
                        + " %m.Command xml name %s.inputOnly %c");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "viewOnClick");
        hashMap.put("type", "c");
        hashMap.put("typeName", "");
        hashMap.put(
                "code",
                "%s.setOnClickListener(new View.OnClickListener() {\n"
                        + "@Override\n"
                        + "public void onClick(View _view) {\n"
                        + "%s\n"
                        + "}\n"
                        + "});");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_when_m_view_clicked));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setRecyclerViewLayoutParams");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put(
                "code",
                "RecyclerView.LayoutParams _lp = new"
                        + " RecyclerView.LayoutParams(ViewGroup.LayoutParams.%s,"
                        + " ViewGroup.LayoutParams.%s);\n"
                        + "_view.setLayoutParams(_lp);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "7");
        hashMap.put(
                "spec", Helper.getResString(R.string.ui_spec_set_recyclerviewlayoutparams_width_m_layoutparam));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "refreshingList");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.invalidateViews();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_listview_invalidate_views));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "ListViewAddHeader");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.addHeaderView(%s,%s,%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_listview_add_header_view_m_view_data_s_selecta));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "ListViewAddFooter");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.addFooterView(%s,%s,%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_listview_add_footer_view_m_view_data_s_selecta));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "listViewRemoveHeader");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.removeHeaderView(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_listview_remove_header_m_view));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "listViewRemoveFooter");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.removeFooterView(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_listview_remove_footer_m_view));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "progressdialogCreate");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s = new ProgressDialog(%s.this);");
        hashMap.put("color", "#29A7E4");
        hashMap.put("palette", "7");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_progressdialog_create_in_m_activity));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "listViewSetSelection");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.setSelection((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "7");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_listview_set_selection_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "EditTextdiableSuggestion");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.setInputType(InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_edittext_disable_suggestions));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "EditTextLines");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.setLines(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_edittext_set_lines_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "EditTextSingleLine");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.setSingleLine(%2$s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_edittext_singleline_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "EditTextShowError");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "((EditText)%s).setError(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_edittext_show_error_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "EditTextSelectAll");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "((EditText)%s).selectAll();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_edittext_select_all_text));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "EditTextSetSelection");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "((EditText)%s).setSelection((int)%s, (int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_edittext_set_selection_start_d_end_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "EditTextSetMaxLines");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "((EditText)%s).setMaxLines((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_edittext_set_max_lines_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "EdittextGetselectionStart");
        hashMap.put("type", "d");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.getSelectionStart()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_edittext_get_selection_start));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "EdittextGetselectionEnd");
        hashMap.put("type", "d");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.getSelectionEnd()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_edittext_get_selection_end));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "performClick");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.performClick();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "0");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_performclick));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "AsyncTaskExecute");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "new %s().execute(%s);");
        hashMap.put("color", "#29A7E4");
        hashMap.put("palette", "7");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_asynctask_execute_message_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "AsyncTaskPublishProgress");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "publishProgress((int)%s);");
        hashMap.put("color", "#29A7E4");
        hashMap.put("palette", "7");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_publish_progress_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "progressdialogSetCanceledOutside");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.setCanceledOnTouchOutside(%s);");
        hashMap.put("color", "#29A7E4");
        hashMap.put("palette", "7");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_progressdialog_setcancelablewhentouchoutside_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "datePickerDialogShow");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "DialogFragment datePicker = new DatePickerFragment();\r\n"
                        + "datePicker.show(getSupportFragmentManager(), \"datePicker\");");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_datepickerdialog_show));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "timePickerDialogShow");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.show();");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_timepickerdialog_show));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "imageCrop");
        hashMap.put("type", " ");
        hashMap.put("code", "SketchwareUtil.CropImage(this, %s, (int) %s);");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_cropimageview_fromfilepath_s_requestcode_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "isConnected");
        hashMap.put("type", " ");
        hashMap.put("code", "SketchwareUtil.isConnected(getApplicationContext())");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_isconnected));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "customImport");
        hashMap.put("type", " ");
        hashMap.put("code", "import %s;");
        hashMap.put("color", "#EE7D15");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "import %s.import");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "customImport2");
        hashMap.put("type", " ");
        hashMap.put("code", "import %s;");
        hashMap.put("color", "#EE7D15");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "import %m.import");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "customToast");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "SketchwareUtil.CustomToast(getApplicationContext(), %s, %s, %s, %s, %s,"
                        + " SketchwareUtil.%s);");
        hashMap.put("color", "#8A55D7");
        hashMap.put("palette", "-1");
        hashMap.put(
                "spec",
                Helper.getResString(R.string.ui_spec_customtoast_s_textcolor_m_color_textsize_d_bgcol)
                        + " gravity %m.gravity_t");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "customToastWithIcon");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "SketchwareUtil.CustomToastWithIcon(getApplicationContext(), %s, %s, %s, %s, %s,"
                        + " SketchwareUtil.%s, R.drawable.%s);");
        hashMap.put("color", "#8A55D7");
        hashMap.put("palette", "-1");
        hashMap.put(
                "spec",
                Helper.getResString(R.string.ui_spec_customtoastwithicon_s_textcolor_m_color_textsize)
                        + " cornerRadius %d gravity %m.gravity_t Icon %m.resource");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "LightStatusBar");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);\r\n"
                        + "getWindow().setStatusBarColor(0xFFFFFFFF);");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "LightStatusBar");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "hideKeyboard");
        hashMap.put("type", " ");
        hashMap.put("code", "SketchwareUtil.hideKeyboard(getApplicationContext());");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_hide_keyboard));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "showKeyboard");
        hashMap.put("type", " ");
        hashMap.put("code", "SketchwareUtil.showKeyboard(getApplicationContext());");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_show_keyboard));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "progressdialogSetTitle");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setTitle(%s);");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_progressdialog_settitle_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "progressdialogSetMessage");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setMessage(%s);");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_progressdialog_setmessage_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "progressdialogSetMax");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setMax((int)%s);");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_progressdialog_setmax_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "progressdialogSetProgress");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setProgress((int)%s);");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_progressdialog_setprogress_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "progressdialogSetCancelable");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCancelable(%s);");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_progressdialog_setcancelable_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "progressdialogSetCanceled");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCanceledOnTouchOutside(%s);");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_progressdialog_setcanceledontouchoutside_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "progressdialogSetStyle");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setProgressStyle(ProgressDialog.%s);");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_progressdialog_setprogressstyle_m_styleprogres));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "progressdialogDismiss");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.dismiss();");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_progressdialog_dismiss));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "progressdialogShow");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.show();");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_progressdialog_show));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "startService");
        hashMap.put("type", " ");
        hashMap.put("code", "startService(new Intent(getApplicationContext(), %s.class));");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_startservice_m_activity));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "stopService");
        hashMap.put("type", " ");
        hashMap.put("code", "stopService(new Intent(getApplicationContext(), %s.class));");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_stopservice_m_activity));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "sendBroadcast");
        hashMap.put("type", " ");
        hashMap.put("code", "sendBroadcast(%s);");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_sendbroadcast_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "startActivityWithChooser");
        hashMap.put("type", " ");
        hashMap.put("code", "startActivity(Intent.createChooser(%s, %s));");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_startactivity_m_intent_with_chooser_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "finishAffinity");
        hashMap.put("type", "f");
        hashMap.put("code", "finishAffinity();");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_finish_affinity));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "ternaryString");
        hashMap.put("type", "s");
        hashMap.put("code", "%s ? %s : %s");
        hashMap.put("color", "#E1A928");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_b_s_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "ternaryNumber");
        hashMap.put("type", "d");
        hashMap.put("code", "%s ? (int)%s : (int)%s");
        hashMap.put("color", "#E1A928");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_b_d_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "forLoopIncrease");
        hashMap.put("type", "c");
        hashMap.put("code", "for (%s = %s; %s; %s++) {\r\n%s\r\n}");
        hashMap.put("color", "#E1A928");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "for %m.varInt = %d; %b; %m.varInt++");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "notifyDataSetChanged");
        hashMap.put("type", " ");
        hashMap.put("code", "notifyDataSetChanged();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_refreshdata));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "getLastVisiblePosition");
        hashMap.put("type", "d");
        hashMap.put("code", "%s.getLastVisiblePosition()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.listview getLastVisiblePosition");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "listscrollparam");
        hashMap.put("type", "d");
        hashMap.put("code", "ListView.%s");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.listscrollparam");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "menuInflater");
        hashMap.put("type", " ");
        hashMap.put("code", "getMenuInflater().inflate(R.menu.%s, menu);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_menu_get_menu_from_file_m_menu));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "menuAddItem");
        hashMap.put("type", " ");
        hashMap.put("code", "menu.add(0, %s, 0, %s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_menu_add_id_d_title_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "menuAddMenuItem");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "MenuItem %1$s = menu.add(Menu.NONE, %2$s, Menu.NONE, %3$s);\r\n"
                        + "%1$s.setIcon(R.drawable.%4$s);\r\n"
                        + "%s.setShowAsAction(MenuItem.%5$s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put(
                "spec",
                Helper.getResString(R.string.ui_spec_m_menuitem_add_id_d_title_s_icon_m_resource_show));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "menuAddSubmenu");
        hashMap.put("type", "c");
        hashMap.put("code", "SubMenu %s = menu.addSubMenu(%s);\r\n%s");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_menu_add_m_submenu_title_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "submenuAddItem");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.add(0, %s, 0, %s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_submenu_add_id_d_title_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "getAssetFile");
        hashMap.put("type", " ");
        hashMap.put("code", "java.io.InputStream %s = getAssets().open(%s);");
        hashMap.put("color", "#A1887F");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_inputstream_getfilefromasset_path_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "renameFile");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "{\n"
                        + "java.io.File dYx4Y = new java.io.File(%1$s);\n"
                        + "java.io.File e5Cyk = new java.io.File(%2$s);\n"
                        + "dYx4Y.renameTo(e5Cyk);\n"
                        + "}");
        hashMap.put("color", "#A1887F");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_rename_file_path_s_to_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "copyAssetFile");
        hashMap.put("type", "s");
        hashMap.put("code", "SketchwareUtil.copyFromInputStream(%s)");
        hashMap.put("color", "#A1887F");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_inputstream_to_string));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "sortListmap");
        hashMap.put("type", " ");
        hashMap.put("code", "SketchwareUtil.sortListMap(%s, %s, %s, %s);");
        hashMap.put("color", "#CC5B21");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_sort_m_listmap_key_s_isnumber_b_isascending_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "deleteMapFromListmap");
        hashMap.put("type", "a");
        hashMap.put("code", "%2$s.remove(%1$s);");
        hashMap.put("color", "#CC5B21");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_delete_m_varmap_of_m_listmap));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "html");
        hashMap.put("type", "s");
        hashMap.put("typeName", "");
        hashMap.put("code", "Html.fromHtml(%s)");
        hashMap.put("color", "#5CB721");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_html_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "reverse");
        hashMap.put("type", "s");
        hashMap.put("code", "new StringBuilder(%s).reverse().toString()");
        hashMap.put("color", "#5CB721");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_reverse_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "toHashCode");
        hashMap.put("type", "d");
        hashMap.put("code", "%s.hashCode()");
        hashMap.put("color", "#5CB721");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_tohashcode_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "stringMatches");
        hashMap.put("type", "b");
        hashMap.put("code", "%s.matches(%s)");
        hashMap.put("color", "#5CB721");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_s_matches_regexp_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "stringReplaceFirst");
        hashMap.put("type", "s");
        hashMap.put("code", "%s.replaceFirst(%s, %s)");
        hashMap.put("color", "#5CB721");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_s_replace_first_regexp_s_with_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "stringReplaceAll");
        hashMap.put("type", "s");
        hashMap.put("code", "%s.replaceAll(%s, %s)");
        hashMap.put("color", "#5CB721");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_s_replace_all_regexp_s_with_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "stringSplitToList");
        hashMap.put("type", " ");
        hashMap.put("code", "%3$s = new ArrayList<String>(Arrays.asList(%1$s.split(%2$s)));");
        hashMap.put("color", "#5CB721");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_split_s_regexp_s_into_m_liststr));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "mapContainValue");
        hashMap.put("type", "b");
        hashMap.put("code", "%s.containsValue(%s)");
        hashMap.put("color", "#EE7D15");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_varmap_contain_value_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "getHeight");
        hashMap.put("type", "d");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.getHeight()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.view getHeight");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "getWidth");
        hashMap.put("type", "d");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.getWidth()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.view getWidth");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "removeView");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.removeView(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_removeview_m_view));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "removeViews");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.removeAllViews();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_removeallviews));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "addView");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.addView(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_addview_m_view));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "addViews");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.addView(%s, %s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_addview_m_view_index_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setGravity");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setGravity(Gravity.%s | Gravity.%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_setgravity_m_gravity_v_m_gravity_h));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setImageIdentifier");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "%s.setImageResource(getResources().getIdentifier(%s, \"drawable\","
                        + " getPackageName()));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_imageview_set_image_by_name_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setImageCustomRes");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setImageResource(R.drawable.%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_imageview_setimage_m_image));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "getRating");
        hashMap.put("type", "d");
        hashMap.put("code", "%s.getRating()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.ratingbar getRating");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setRating");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setRating((float)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.ratingbar setRating%d");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setNumStars");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setNumStars((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.ratingbar setNumStars %d");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setStepSize");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setStepSize((float)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.ratingbar setStepSize %d");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "timepickerSetIs24Hour");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setIs24HourView(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.timepicker setIs24Hour %b");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "timepickerSetCurrentHour");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCurrentHour((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.timepicker setCurrentHour %d");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "timepickerSetCurrentMinute");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCurrentMinute((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.timepicker setCurrentMinute%d");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "timepickerSetHour");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setHour((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.timepicker setHour %d");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "timepickerSetMinute");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setMinute((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.timepicker setMinute%d");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "autoComSetData");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "%s.setAdapter(new ArrayAdapter<String>(getBaseContext(),"
                        + " android.R.layout.simple_list_item_1, %s));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.actv setListData %m.listStr");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setThreshold");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setThreshold(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.mactv setThreshold %d");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setTokenizer");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setTokenizer(new MultiAutoCompleteTextView.CommaTokenizer());");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.mactv CommaTokenizer");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "multiAutoComSetData");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "%s.setAdapter(new ArrayAdapter<String>(getBaseContext(),"
                        + " android.R.layout.simple_list_item_1, %s));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.mactv setListData %m.listStr");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "listSetSelector");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setSelector(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_listview_setselector_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "gridSetCustomViewData");
        hashMap.put("type", " ");
        hashMap.put("code", "");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_gridview_setgridcustomviewdata_m_listmap));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "gridSetNumColumns");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setNumColumns((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_gridview_setnumcolumns_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "gridSetColumnWidth");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setColumnWidth((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_gridview_setcolumnwidth_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "gridSetVerticalSpacing");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setVerticalSpacing((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_gridview_setverticalspacing_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "gridSetHorizontalSpacing");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setHorizontalSpacing((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_gridview_sethorizontalspacing_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "gridSetStretchMode");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setStretchMode(GridView.%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.gridview setStretchMode %m.gridstretchmode");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "videoviewSetVideoUri");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setVideoURI(Uri.parse(%s));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.videoview setVideoUri %s");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "videoviewStart");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.start();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.videoview start");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "videoviewPause");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.pause();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.videoview pause");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "videoviewStop");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.stopPlayback();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.videoview stopPlayback");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "videoviewIsPlaying");
        hashMap.put("type", "b");
        hashMap.put("code", "%s.isPlaying()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.videoview isPlaying");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "videoviewCanPause");
        hashMap.put("type", "b");
        hashMap.put("code", "%s.canPause()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.videoview canPause");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "videoviewCanSeekForward");
        hashMap.put("type", "b");
        hashMap.put("code", "%s.canSeekForward()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.videoview canSeekForward");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "videoviewCanSeekBackward");
        hashMap.put("type", "b");
        hashMap.put("code", "%s.canSeekBackward()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.videoview canSeekBackward");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "videoviewGetDuration");
        hashMap.put("type", "d");
        hashMap.put("code", "%s.getDuration()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.videoview getDuration");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "videoviewGetCurrentPosition");
        hashMap.put("type", "d");
        hashMap.put("code", "%s.getCurrentPosition()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.videoview getCurrentPosition");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "listSetTranscriptMode");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.setTranscriptMode(ListView.%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_listview_settranscriptmode_m_transcriptmode));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "listSetStackFromBottom");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s.setStackFromBottom(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_listview_setstackfrombottom_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setElevation");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setElevation((float)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_setelevation_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setTextSize");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setTextSize((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_textview_settextsize_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setColorFilterView");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.getBackground().setColorFilter(%s, PorterDuff.Mode.%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_setcolorfilter_m_color_with_m_porterduff));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setCornerRadiusView");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "%s.setBackground(new GradientDrawable() { public GradientDrawable getIns(int a,"
                        + " int b) { this.setCornerRadius(a); this.setColor(b); return this; }"
                        + " }.getIns((int)%s, %s));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_setcornerradius_d_color_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setGradientBackground");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "%s.setBackground(new GradientDrawable(GradientDrawable.Orientation.BR_TL, new"
                        + " int[] {%s,%s}));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_setgradientbackground_m_color_and_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setStrokeView");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "%s.setBackground(new GradientDrawable() { public GradientDrawable getIns(int a,"
                        + " int b, int c) { this.setStroke(a, b); this.setColor(c); return this; }"
                        + " }.getIns((int)%s, %s, %s));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_setstroke_d_strokecolor_m_color_bgcolor_m));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setRadiusAndStrokeView");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "%s.setBackground(new GradientDrawable() { public GradientDrawable getIns(int a,"
                        + " int b, int c, int d) { this.setCornerRadius(a); this.setStroke(b, c);"
                        + " this.setColor(d); return this; } }.getIns((int)%s, (int)%s, %s, %s));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put(
                "spec",
                Helper.getResString(R.string.ui_spec_m_view_setcornerradius_d_stroke_d_strokecolor_m_));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "showSnackbar");
        hashMap.put("type", "c");
        hashMap.put(
                "code",
                "com.google.android.material.snackbar.Snackbar.make(%s, %s,"
                        + " com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).setAction(%s,"
                        + " new View.OnClickListener(){\r\n"
                        + "@Override\r\n"
                        + "public void onClick(View _view) {\r\n"
                        + "%s\r\n"
                        + "}\r\n"
                        + "}).show();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_showsnackbar_text_s_actiontext_s_onclick));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "addTab");
        hashMap.put("type", " ");
        hashMap.put("code", "%1$s.addTab(%1$s.newTab().setText(%2$s));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_tablayout_addtabtitle_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setupWithViewPager");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setupWithViewPager(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_tablayout_setupwithviewpager_m_viewpager));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setInlineLabel");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setInlineLabel(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_tablayout_setinlinelabel_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setTabTextColors");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setTabTextColors(%s, %s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_tablayout_settabtextcolors_normal_m_color_sele));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setTabRippleColor");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "%s.setTabRippleColor(new android.content.res.ColorStateList(new int[][]{new"
                        + " int[]{android.R.attr.state_pressed}}, \r\n\r\n"
                        + "new int[] {%s}));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_tablayout_settabripplecolor_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setSelectedTabIndicatorColor");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setSelectedTabIndicatorColor(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_tablayout_setselectedtabindicatorcolor_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setSelectedTabIndicatorHeight");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setSelectedTabIndicatorHeight(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_tablayout_setselectedtabindicatorheight_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "returnTitle");
        hashMap.put("type", "f");
        hashMap.put("code", "return %s;");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_return_title_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "returnFragment");
        hashMap.put("type", "f");
        hashMap.put("code", "return new %s();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_return_fragment_m_activity));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "bottomMenuAddItem");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.getMenu().add(0, %s, 0, %s).setIcon(R.drawable.%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_bottomnavigation_add_item_id_d_title_s_icon_m_));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "codeviewSetCode");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCode(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_codeview_setcode_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "codeviewSetTheme");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setTheme(Theme.%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_codeview_settheme_m_cv_theme));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "codeviewSetLanguage");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setLanguage(Language.%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_codeview_setlanguage_m_cv_language));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "codeviewApply");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.apply();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.codeview apply");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "fabIcon");
        hashMap.put("type", " ");
        hashMap.put("code", "_fab.setImageResource(R.drawable.%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_fab_set_icon_m_resource));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "fabSize");
        hashMap.put("type", " ");
        hashMap.put("code", "_fab.setSize(FloatingActionButton.SIZE_%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_fab_setsize_m_fabsize));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "fabVisibility");
        hashMap.put("type", " ");
        hashMap.put("code", "_fab.%s();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_fab_setvisibility_m_fabvisible));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBgDrawable");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setBackgroundDrawable(getResources().getDrawable(R.drawable.%s));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_setbackgrounddrawable_m_drawable));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setCardBackgroundColor");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCardBackgroundColor(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_cardview_setcardbackgroundcolor_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setCardRadius");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setRadius((float)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_cardview_setcornerradius_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setCardElevation");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCardElevation((float)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_cardview_setcardelevation_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setPreventCornerOverlap");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setPreventCornerOverlap(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_cardview_setpreventcorneroverlap_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setUseCompatPadding");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setUseCompatPadding(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_cardview_setusecompatpadding_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "spnSetCustomViewData");
        hashMap.put("type", " ");
        hashMap.put("code", "");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_spinner_setspinnercustomviewdata_m_listmap));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "lottieSetAnimationFromAsset");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setAnimation(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_lottie_setanimationfromasset_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "lottieSetAnimationFromJson");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setAnimationFromJson(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_lottie_setanimationfromjson_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "lottieSetAnimationFromUrl");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setAnimationFromUrl(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_lottie_setanimationfromurl_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "lottieSetRepeatCount");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setRepeatCount((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_lottie_setrepeatcount_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "lottieSetSpeed");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setSpeed((float)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_lottie_setspeed_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "firebasestorageCancelUploads");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "if (_%1$s_upload_task != null) { _%1$s_upload_task.cancel(); }");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_firebasestorage_cancel_upload));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "firebasestorageStartUploadTasks");
        hashMap.put("type", "c");
        hashMap.put("typeName", "firebase");
        hashMap.put("code", "// Start the upload\r\nUploadTask %2$s = %1$s.child(%4$s).putFile(Uri.fromFile(new File(%3$s)));\r\n\r\n// Set up listeners\r\n%2$s.addOnFailureListener(_%1$s_failure_listener)\r\n    .addOnProgressListener(_%1$s_upload_progress_listener)\r\n    .continueWithTask(new Continuation<UploadTask.TaskSnapshot, Task<Uri>>() {\r\n        @Override\r\n        public Task<Uri> then(Task<UploadTask.TaskSnapshot> task) throws Exception {\r\n            return %1$s.child(%4$s).getDownloadUrl();\r\n        }\r\n    })\r\n%5$s");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_firebasestorage_upload_task_s_path_s_name_as_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "firebasestorageTaskCompletions");
        hashMap.put("type", "e");
        hashMap.put("typeName", "uploading");
        hashMap.put("code", ".addOnCompleteListener(task -> {\r\n    if (!task.isSuccessful()) {\r\n%1$s\r\n        Exception exception = task.getException();\r\n        Toast.makeText(getApplicationContext(), \"Upload failed: \" + (exception != null ? exception.getMessage() : \"\"), Toast.LENGTH_SHORT).show();\r\n    } else {\r\n%2$s\r\n    }\r\n});");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_if_task_failed));
        hashMap.put("spec2", Helper.getResString(R.string.ui_spec_else_if_task_succeeded));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "firebasestorageCancelTasks");
        hashMap.put("type", " ");
        hashMap.put("typeName", "cancele");
        hashMap.put("code", "%1$s.cancel();");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_cancel_upload_task_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "firebasestorageGetDownloadUrls");
        hashMap.put("type", "c");
        hashMap.put("typeName", "urls");
        hashMap.put("code", "Object result = task.getResult();\r\nif (result instanceof Uri) {\r\n    Uri downloadUri = (Uri) result;\r\n    %1$s = downloadUri.toString();\r\n%2$s\r\n}");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_get_download_url_to_m_varstr));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "vibratorPerformHapticEffects");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "if (Build.VERSION.SDK_INT >= 29) { %1$s.vibrate(VibrationEffect.createPredefined(VibrationEffect.%2$s)); } else { %1$s.vibrate(20); }");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_vibrator_perform_haptic_effect_m_hapticeffect));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "vibratorVibrateWithAmplitudes");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "if (Build.VERSION.SDK_INT >= 26) { %1$s.vibrate(VibrationEffect.createOneShot((long)%2$s, (int)%3$s)); } else { %1$s.vibrate((long)%2$s); }");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_vibrator_vibrate_for_d_ms_with_amplitude_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "vibratorCancels");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%1$s.cancel();");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_vibrator_cancel_vibration));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "viewPerformHapticFeedbacks");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%1$s.performHapticFeedback(HapticFeedbackConstants.%2$s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_view_perform_haptic_feedback_m_hapticfeedback));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerSetCustomViewData");
        hashMap.put("type", " ");
        hashMap.put("code", "");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_recyclerview_setrecyclercustomviewdata_m_listm));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerSetLayoutManager");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setLayoutManager(new LinearLayoutManager(this));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_recyclerview_setlayoutmanager));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerSetLayoutManagerHorizontal");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "%s.setLayoutManager(new LinearLayoutManager(this,LinearLayoutManager.HORIZONTAL,"
                        + " false));");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_recyclerview_set_horizontal_layoutmanager));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerSetHasFixedSize");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setHasFixedSize(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_recyclerview_sethasfixedsize_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerSmoothScrollToPosition");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.smoothScrollToPosition((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_recyclerview_smoothscrolltoposition_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerScrollToPosition");
        hashMap.put("type", " ");
        hashMap.put("code", "%1$s.scrollToPosition((int)%2$s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_recyclerview_scrolltoposition_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerScrollToPositionWithOffset");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                " ((LinearLayoutManager) %s.getLayoutManager()).scrollToPositionWithOffset((int)%s,"
                        + " (int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_recyclerview_scrolltoposition_d_offset_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerNotifyDataSetChanged");
        hashMap.put("type", " ");
        hashMap.put("code", "if (%1$s.getAdapter() != null) %1$s.getAdapter().notifyDataSetChanged();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_recyclerview_refresh_data));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerNotifyItemChanged");
        hashMap.put("type", " ");
        hashMap.put("code", "if (%1$s.getAdapter() != null) %1$s.getAdapter().notifyItemChanged((int)%2$s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_recyclerview_notifyitemchanged_at_position_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerNotifyItemInserted");
        hashMap.put("type", " ");
        hashMap.put("code", "if (%1$s.getAdapter() != null) %1$s.getAdapter().notifyItemInserted((int)%2$s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_recyclerview_notifyiteminserted_at_position_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerNotifyItemRemoved");
        hashMap.put("type", " ");
        hashMap.put("code", "if (%1$s.getAdapter() != null) %1$s.getAdapter().notifyItemRemoved((int)%2$s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_recyclerview_notifyitemremoved_at_position_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerGetItemCount");
        hashMap.put("type", "d");
        hashMap.put("code", "(%1$s.getAdapter() != null ? %1$s.getAdapter().getItemCount() : 0)");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.recyclerview getItemCount");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "recyclerscrollparam");
        hashMap.put("type", "d");
        hashMap.put("code", "RecyclerView.%s");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.recyclerscrollparam");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "pagerscrollparam");
        hashMap.put("type", "d");
        hashMap.put("code", "ViewPager.%s");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.pagerscrollparam");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "pagerSetCustomViewData");
        hashMap.put("type", " ");
        hashMap.put("code", "");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_viewpager_setpagercustomviewdata_m_listmap));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "pagerSetFragmentAdapter");
        hashMap.put("type", " ");
        hashMap.put("code", "%2$s.setTabCount(%3$s);\r\n%1$s.setAdapter(%2$s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_viewpager_setfragmentadapter_m_fragmentadapter));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "pagerGetOffscreenPageLimit");
        hashMap.put("type", "d");
        hashMap.put("code", "%s.getOffscreenPageLimit()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_viewpager_getoffscreenpagelimit));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "pagerSetOffscreenPageLimit");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setOffscreenPageLimit((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_viewpager_setoffscreenpagelimit_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "pagerGetCurrentItem");
        hashMap.put("type", "d");
        hashMap.put("code", "%s.getCurrentItem()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_viewpager_getcurrentitem));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "pagerSetCurrentItem");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCurrentItem((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_viewpager_setcurrentitem_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "onSwipeRefreshLayout");
        hashMap.put("type", "c");
        hashMap.put(
                "code",
                "%s.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {\r\n"
                        + "@Override\r\n"
                        + "public void onRefresh() {\r\n"
                        + "%s\r\n"
                        + "}\r\n"
                        + "});");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_when_m_swiperefreshlayout_refreshed));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setRefreshing");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setRefreshing(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_swiperefreshlayout_setrefreshing_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "viewOnLongClick");
        hashMap.put("type", "c");
        hashMap.put(
                "code",
                "%s.setOnLongClickListener(new View.OnLongClickListener() {\r\n"
                        + "@Override\r\n"
                        + "public boolean onLongClick(View _view) {\r\n"
                        + "%s\r\n"
                        + "return true;\r\n"
                        + "}\r\n"
                        + "});");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_when_m_view_long_clicked));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "viewOnTouch");
        hashMap.put("type", "c");
        hashMap.put(
                "code",
                "%s.setOnTouchListener(new View.OnTouchListener(){\r\n"
                        + "@Override\r\n"
                        + "public boolean onTouch(View _view, MotionEvent _motionEvent){\r\n"
                        + "%s\r\n"
                        + "return true;\r\n"
                        + "}\r\n"
                        + "});");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_when_m_view_touched));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "checkboxOnChecked");
        hashMap.put("type", "c");
        hashMap.put(
                "code",
                "%s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {\r\n"
                        + "@Override\r\n"
                        + "public void onCheckedChanged(CompoundButton cb, boolean isChecked) {\r\n"
                        + "%s\r\n"
                        + "}});");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_when_m_checkbox_checked));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "checkboxIsChecked");
        hashMap.put("type", "b");
        hashMap.put("code", "isChecked");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_ischecked));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "getBadgeCount");
        hashMap.put("type", "d");
        hashMap.put("code", "%s.getBadgeCount();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.badgeview getBadgeCount");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBadgeNumber");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setBadgeCount(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.badgeview setBadgeNumber %d");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBadgeString");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setBadgeCount(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.badgeview setBadgeString %s");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBadgeBackground");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setBadgeBackground(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.badgeview setBadgeBackground %m.color");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBadgeTextColor");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setTextColor(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.badgeview setBadgeTextColor %m.color");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBadgeTextSize");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setTextSize((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.badgeview setBadgeTextSize %d");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setCustomLetter");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCustomLetter(new String[]%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_sidebar_setcustomletter_string_s_inputonly));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBubbleColor");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setBubbleColor(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_bubblelayout_m_view_setbubblecolor_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBubbleStrokeColor");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setStrokeColor(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_bubblelayout_m_view_setstrokecolor_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBubbleStrokeWidth");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setStrokeWidth((float)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_bubblelayout_m_view_setstrokewidth_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBubbleCornerRadius");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCornersRadius((float)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_bubblelayout_m_view_setcornerradius_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBubbleArrowHeight");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setArrowHeight((float)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_bubblelayout_m_view_setarrowheight_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBubbleArrowWidth");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setArrowWidth((float)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_bubblelayout_m_view_setarrowwidth_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setBubbleArrowPosition");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setArrowPosition((float)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_bubblelayout_m_view_setarrowposition_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "patternToString");
        hashMap.put("type", "s");
        hashMap.put("code", "PatternLockUtils.patternToString(%s, %s)");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_patternview_getpattern_from_m_liststr_to_strin));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "patternToMD5");
        hashMap.put("type", "s");
        hashMap.put("code", "PatternLockUtils.patternToMD5(%s, %s)");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_patternview_getpattern_from_m_liststr_to_md5));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "patternToSha1");
        hashMap.put("type", "s");
        hashMap.put("code", "PatternLockUtils.patternToSha1(%s, %s)");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_patternview_getpattern_from_m_liststr_to_sha1));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "patternSetDotCount");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setDotCount((int)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_patternview_setdotcount_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "patternSetNormalStateColor");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setNormalStateColor(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_patternview_setnormalstatecolor_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "patternSetCorrectStateColor");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCorrectStateColor(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_patternview_setcorrectstatecolor_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "patternSetWrongStateColor");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setWrongStateColor(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_patternview_setwrongstatecolor_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "patternSetViewMode");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setViewMode(PatternLockView.PatternViewMode.%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_patternview_setviewmode_m_patternviewmode));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "patternLockClear");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.clearPattern();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_patternview_clearpattern));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "tilSetBoxBgColor");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setBoxBackgroundColor(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_textinputlayout_setboxbackgroundcolor_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "tilSetBoxStrokeColor");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setBoxStrokeColor(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_textinputlayout_setboxstrokecolor_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "tilSetBoxBgMode");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_textinputlayout_setboxbackgroundmode_m_til_box));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "tilSetBoxCornerRadii");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setBoxCornerRadii((float)%s, (float)%s, (float)%s, (float)%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_textinputlayout_setboxcornerradius_tl_d_tr_d_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "tilSetError");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setError(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_textinputlayout_seterror_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "tilSetErrorEnabled");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setErrorEnabled(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_textinputlayout_seterrorenabled_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "tilSetCounterEnabled");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCounterEnabled(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_textinputlayout_setcounterenabled_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "tilSetCounterMaxLength");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setCounterMaxLength(%s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_textinputlayout_setcountermaxlength_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "tilGetCounterMaxLength");
        hashMap.put("type", "d");
        hashMap.put("code", "%s.getCounterMaxLength()");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_textinputlayout_getcountermaxlength));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "YTPVLifecycle");
        hashMap.put("type", " ");
        hashMap.put("code", "getLifecycle().addObserver(%1$s);");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.youtubeview getLifecycle");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "YTPVSetListener");
        hashMap.put("type", "c");
        hashMap.put(
                "code",
                "%1$s.addYouTubePlayerListener(new AbstractYouTubePlayerListener() {\r\n"
                        + "  @Override\r\n"
                        + "  public void onReady(@NonNull YouTubePlayer youTubePlayer) {\r\n"
                        + "    String videoId = %2$s;\r\n"
                        + "    youTubePlayer.cueVideo(videoId, 0);\r\n"
                        + "    %3$s\r\n"
                        + "  }\r\n"
                        + "});");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_youtubeview_addyoutubeplayerlistener_videoid_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "launchApp");
        hashMap.put("type", " ");
        hashMap.put("code", "%s = getPackageManager().getLaunchIntentForPackage(%s);");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_intent_set_app_package_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "changeStatebarColour");
        hashMap.put("type", " ");
        hashMap.put(
                "code",
                "if (Build.VERSION.SDK_INT > Build.VERSION_CODES.KITKAT) {\r\n"
                        + "final Window window = %s.this.getWindow();\r\n"
                        + "window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);\r\n"
                        + "window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);\r\n"
                        + "window.setStatusBarColor(%s);\r\n"
                        + "}");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_activity_set_statebar_color_m_color));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "Dialog SetIcon");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.setIcon(R.drawable.%s);");
        hashMap.put("color", "#2CA5E2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_dialog_seticon_m_resource_bg));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "ViewPagerNotifyOnDtatChange");
        hashMap.put("type", " ");
        hashMap.put("code", "((PagerAdapter)%s.getAdapter()).notifyDataSetChanged();");
        hashMap.put("color", "#4A6CD4");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "%m.viewpager notifyDataSetChanged");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "returnMap");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "return %s;");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "return %m.varMap");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "returnListStr");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "return %s;");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "return %m.listStr");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "returnListMap");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "return %s;");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "return %m.listMap");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "returnView");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "return %s;");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "return %m.view");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "repeatKnownNum");
        hashMap.put("type", "c");
        hashMap.put("typeName", "");
        hashMap.put("code", "for (int %2$s = 0; %2$s < (int)(%1$s); %2$s++) {\r\n%3$s\r\n}");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_repeat_d_s_inputonly));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "whileLoop");
        hashMap.put("type", "c");
        hashMap.put("typeName", "");
        hashMap.put("code", "while(%s) {\r\n%s\r\n}");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_while_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "tryCatch");
        hashMap.put("type", "e");
        hashMap.put("typeName", "");
        hashMap.put("code", "try {\r\n%s\r\n} catch (Exception e) {\r\n%s\r\n}");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "try");
        hashMap.put("spec2", "catch");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "switchStr");
        hashMap.put("type", "c");
        hashMap.put("typeName", "");
        hashMap.put("code", "switch(%s) {\r\n%s\r\n}");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_switch_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "switchNum");
        hashMap.put("type", "c");
        hashMap.put("typeName", "");
        hashMap.put("code", "switch((int)%s) {\r\n%s\r\n}");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_switch_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "caseStr");
        hashMap.put("type", "c");
        hashMap.put("typeName", "");
        hashMap.put("code", "case %s: {\r\n%s\r\nbreak;\r\n}");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_case_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "caseNum");
        hashMap.put("type", "c");
        hashMap.put("typeName", "");
        hashMap.put("code", "case ((int)%s): {\r\n%s\r\nbreak;\r\n}");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_case_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "defaultSwitch");
        hashMap.put("type", "c");
        hashMap.put("typeName", "");
        hashMap.put("code", "default: {\r\n%s\r\nbreak;\r\n}");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "default");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "returnString");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "return (%s);");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "return %s");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "returnNumber");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "return (%s);");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "return %d");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "returnBoolean");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "return (%s);");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", "return %b");
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "reverseList");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "Collections.reverse(%s);");
        hashMap.put("color", "#cc5b22");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_reverse_m_list));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "shuffleList");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "Collections.shuffle(%s);");
        hashMap.put("color", "#cc5b22");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_shuffle_m_list));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "sortList");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "Collections.sort(%s);");
        hashMap.put("color", "#cc5b22");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_sort_m_liststr));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "sortListnum");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "Collections.sort(%s);");
        hashMap.put("color", "#cc5b22");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_sort_m_listint));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "swapInList");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "Collections.swap(%s, (int)(%s), (int)(%s));");
        hashMap.put("color", "#cc5b22");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_swap_m_list_position_d_with_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "getMapAtPosListmap");
        hashMap.put("type", "a");
        hashMap.put("typeName", "");
        hashMap.put("code", "%2$s.get((int)(%1$s))");
        hashMap.put("color", "#cc5b22");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_get_map_at_d_of_m_listmap));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setMapAtPosListmap");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%3$s.set((int)(%2$s), %1$s);");
        hashMap.put("color", "#cc5b22");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_set_m_varmap_at_d_of_m_listmap));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setAtPosListstr");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%3$s.set((int)%2$s, %1$s);");
        hashMap.put("color", "#cc5b22");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_set_s_at_d_of_m_liststr));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "setAtPosListnum");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%3$s.set((int)%2$s, %1$s);");
        hashMap.put("color", "#cc5b22");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_set_d_at_d_of_m_listint));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "GsonListTojsonString");
        hashMap.put("type", "s");
        hashMap.put("typeName", "");
        hashMap.put("code", "new Gson().toJson(%s)");
        hashMap.put("color", "#5cb722");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_list_to_json_string));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "GsonStringToListString");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put(
                "code",
                "%2$s = new Gson().fromJson(%1$s, new"
                        + " TypeToken<ArrayList<String>>(){}.getType());");
        hashMap.put("color", "#5cb722");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_json_s_to_m_liststr));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "GsonStringToListNumber");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put(
                "code",
                "%2$s = new Gson().fromJson(%1$s, new"
                        + " TypeToken<ArrayList<Double>>(){}.getType());");
        hashMap.put("color", "#5cb722");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_json_s_to_m_listint));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "hashmapGetNumber");
        hashMap.put("type", "d");
        hashMap.put("code", "(double)%s.get(%s)");
        hashMap.put("palette", "-1");
        hashMap.put("color", "#ee7d15");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_varmap_get_number_key_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "hashmapPutNumber");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.put(%s, (int)(%s));");
        hashMap.put("palette", "-1");
        hashMap.put("color", "#ee7d15");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_varmap_put_key_s_value_int_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "hashmapPutNumber2");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.put(%s, (double)(%s));");
        hashMap.put("palette", "-1");
        hashMap.put("color", "#ee7d15");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_varmap_put_key_s_value_double_d));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "hashmapGetBoolean");
        hashMap.put("type", "b");
        hashMap.put("code", "(boolean)%s.get(%s)");
        hashMap.put("palette", "-1");
        hashMap.put("color", "#ee7d15");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_varmap_get_boolean_key_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "hashmapPutBoolean");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.put(%s, %s);");
        hashMap.put("palette", "-1");
        hashMap.put("color", "#ee7d15");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_varmap_put_key_s_value_b));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "hashmapGetMap");
        hashMap.put("type", "a");
        hashMap.put("code", "(HashMap<String,Object>)%s.get(%s)");
        hashMap.put("palette", "-1");
        hashMap.put("color", "#ee7d15");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_varmap_get_map_key_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "hashmapPutMap");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.put(%s, %s);");
        hashMap.put("palette", "-1");
        hashMap.put("color", "#ee7d15");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_varmap_put_key_s_value_m_varmap));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "hashmapListstr");
        hashMap.put("type", "l");
        hashMap.put("typeName", "List String");
        hashMap.put("code", "(ArrayList<String>)%s.get(%s)");
        hashMap.put("palette", "-1");
        hashMap.put("color", "#ee7d15");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_varmap_get_list_string_key_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "hashmapPutListstr");
        hashMap.put("type", " ");
        hashMap.put("code", "%s.put(%s, %s);");
        hashMap.put("palette", "-1");
        hashMap.put("color", "#ee7d15");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_varmap_put_key_s_value_m_liststr));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "hashmapGetListmap");
        hashMap.put("type", "l");
        hashMap.put("typeName", "List Map");
        hashMap.put("code", "(ArrayList<HashMap<String,Object>>)%s.get(%s)");
        hashMap.put("palette", "-1");
        hashMap.put("color", "#ee7d15");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_varmap_get_list_map_key_s));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "hashmapPutListmap");
        hashMap.put("type", " ");
        hashMap.put("color", "#ee7d15");
        hashMap.put("code", "%s.put(%s, %s);");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_varmap_put_key_s_value_m_listmap));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "addSourceDirectly");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s");
        hashMap.put("color", "#5cb722");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_add_source_directly_s_inputonly));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "asdBoolean");
        hashMap.put("type", "b");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s");
        hashMap.put("color", "#5cb722");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_boolean_s_inputonly));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "asdNumber");
        hashMap.put("type", "d");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s");
        hashMap.put("color", "#5cb722");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_number_s_inputonly));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "asdString");
        hashMap.put("type", "s");
        hashMap.put("typeName", "");
        hashMap.put("code", "%s");
        hashMap.put("color", "#5cb722");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_string_s_inputonly));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "RepeatKnownNumDescending");
        hashMap.put("type", "c");
        hashMap.put("typeName", "");
        hashMap.put("code", "for (int %2$s = ((int) %1$s - 1); %2$s > -1; %2$s--) {\r\n%3$s\r\n}");
        hashMap.put("color", "#e1a92a");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_repeat_d_s_inputonly_2));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "interstitialAdLoad");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put(
                "code",
                "{\r\n"
                        + "AdRequest adRequest = new AdRequest.Builder().build();\r\n"
                        + "InterstitialAd.load(%2$s.this, _ad_unit_id, adRequest,"
                        + " _%1$s_interstitial_ad_load_callback);\r\n"
                        + "}");
        hashMap.put("color", "#2aa4e2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_interstitialad_load_in_m_activity));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "interstitialAdShow");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put(
                "code",
                "if (%1$s != null) {\r\n"
                        + "%1$s.show(%2$s.this);\r\n"
                        + "} else {\r\n"
                        + "SketchwareUtil.showMessage(getApplicationContext(), \"Error: InterstitialAd"
                        + " %1$s hasn't been loaded yet!\");\r\n"
                        + "}");
        hashMap.put("color", "#2aa4e2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_interstitialad_show_ad_in_m_activity));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "interstitialAdIsLoaded");
        hashMap.put("type", "b");
        hashMap.put("typeName", "");
        hashMap.put("code", "%1$s != null");
        hashMap.put("color", "#2aa4e2");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_m_interstitialad_is_loaded));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "interstitialAdRegisterFullScreenContentCallback");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "");
        hashMap.put("color", "#2aa4e2");
        hashMap.put("palette", "-1");
        hashMap.put(
                "spec",
                Helper.getResString(R.string.ui_spec_ad_interstitial_callbacks));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "rewardedAdRegisterFullScreenContentCallback");
        hashMap.put("type", " ");
        hashMap.put("typeName", "");
        hashMap.put("code", "");
        hashMap.put("color", "#2aa4e2");
        hashMap.put("palette", "-1");
        hashMap.put(
                "spec",
                Helper.getResString(R.string.ui_spec_ad_video_callbacks));
        arrayList.add(hashMap);

        hashMap = new HashMap<>();
        hashMap.put("name", "getResString");
        hashMap.put("type", "s");
        hashMap.put("code", "getString(%s)");
        hashMap.put("color", "#7c83db");
        hashMap.put("palette", "-1");
        hashMap.put("spec", Helper.getResString(R.string.ui_spec_get_string_from_m_resstring));
        arrayList.add(hashMap);
    }

    private static boolean showAll() {
        return ConfigActivity.isSettingEnabled(ConfigActivity.SETTING_ALWAYS_SHOW_BLOCKS)
                || ConfigActivity.isSettingEnabled(ConfigActivity.SETTING_SHOW_EVERY_SINGLE_BLOCK);
    }

    private static boolean showBuiltIn() {
        return ConfigActivity.isSettingEnabled(ConfigActivity.SETTING_SHOW_BUILT_IN_BLOCKS)
                || ConfigActivity.isSettingEnabled(ConfigActivity.SETTING_SHOW_EVERY_SINGLE_BLOCK);
    }

    public static void primaryBlocksA(
            LogicEditorActivity logicEditorActivity,
            boolean isBoolUsed,
            boolean isIntUsed,
            boolean isStrUsed,
            boolean isMapUsed) {
        logicEditorActivity.a(logicEditorActivity.getString(R.string.palette_section_blocks), getTitleBgColor(logicEditorActivity));
        if (showAll() || isBoolUsed) {
            logicEditorActivity.a(" ", "setVarBoolean");
        }
        if (showAll() || isIntUsed) {
            logicEditorActivity.a(" ", "setVarInt");
            logicEditorActivity.a(" ", "increaseInt");
            logicEditorActivity.a(" ", "decreaseInt");
        }
        if (showAll() || isStrUsed) {
            logicEditorActivity.a(" ", "setVarString");
        }
        if (showAll() || isMapUsed) {
            logicEditorActivity.a(" ", "mapCreateNew");
            logicEditorActivity.a(logicEditorActivity.getString(R.string.palette_section_map_put), getTitleBgColor(logicEditorActivity));
            logicEditorActivity.a(" ", "mapPut");
        }
        if (showBuiltIn() && (showAll() || isMapUsed)) {
            logicEditorActivity.a(" ", "hashmapPutNumber");
            logicEditorActivity.a(" ", "hashmapPutNumber2");
            logicEditorActivity.a(" ", "hashmapPutBoolean");
            logicEditorActivity.a(" ", "hashmapPutMap");
            logicEditorActivity.a(" ", "hashmapPutListstr");
            logicEditorActivity.a(" ", "hashmapPutListmap");
        }
        if (showAll() || isMapUsed) {
            logicEditorActivity.a(logicEditorActivity.getString(R.string.palette_section_map_get), getTitleBgColor(logicEditorActivity));
            logicEditorActivity.a("s", "mapGet");
        }
        if (showBuiltIn() && (showAll() || isMapUsed)) {
            logicEditorActivity.a("d", "hashmapGetNumber");
            logicEditorActivity.a("b", "hashmapGetBoolean");
            logicEditorActivity.a("a", "hashmapGetMap");
            logicEditorActivity.a("", "l", "List String", "hashmapListstr");
            logicEditorActivity.a("", "l", "List Map", "hashmapGetListmap");
        }
        if (showAll() || isMapUsed) {
            logicEditorActivity.a(logicEditorActivity.getString(R.string.palette_section_map_general), getTitleBgColor(logicEditorActivity));
            logicEditorActivity.a("b", "mapIsEmpty");
            logicEditorActivity.a("b", "mapContainKey");
            logicEditorActivity.a("b", "mapContainValue");
            logicEditorActivity.a("d", "mapSize");
            logicEditorActivity.a(" ", "mapRemoveKey");
            logicEditorActivity.a(" ", "mapClear");
            logicEditorActivity.a(" ", "mapGetAllKeys");
        }
    }

    public static void primaryBlocksB(
            LogicEditorActivity logicEditorActivity,
            boolean isListNumUsed,
            boolean isListStrUsed,
            boolean isListMapUsed) {
        String eventName = logicEditorActivity.eventName;
        boolean inOnBindCustomViewEvent = eventName.equals("onBindCustomView");
        boolean inOnFilesPickedEvent = eventName.equals("onFilesPicked");
        if (showAll() || isListNumUsed) {
            logicEditorActivity.a(logicEditorActivity.getString(R.string.palette_section_list_number), getTitleBgColor(logicEditorActivity));
            logicEditorActivity.a("b", "containListInt");
            logicEditorActivity.a("d", "getAtListInt");
            logicEditorActivity.a("d", "indexListInt");
            logicEditorActivity.a(" ", "addListInt");
            logicEditorActivity.a(" ", "insertListInt");
        }
        if (showBuiltIn() && (showAll() || isListNumUsed)) {
            logicEditorActivity.a(" ", "setAtPosListnum");
        }
        if (showBuiltIn() && (showAll() || isListNumUsed)) {
            logicEditorActivity.a(" ", "sortListnum");
        }
        if (showAll() || isListStrUsed || inOnFilesPickedEvent) {
            logicEditorActivity.a(logicEditorActivity.getString(R.string.palette_section_list_string), getTitleBgColor(logicEditorActivity));
            logicEditorActivity.a("b", "containListStr");
            logicEditorActivity.a("d", "indexListStr");
            logicEditorActivity.a("s", "getAtListStr");
            logicEditorActivity.a(" ", "addListStr");
            logicEditorActivity.a(" ", "insertListStr");
        }
        if (showBuiltIn() && (showAll() || isListStrUsed)) {
            logicEditorActivity.a(" ", "setAtPosListstr");
        }
        if (showAll() || isListStrUsed) {
            logicEditorActivity.a(" ", "sortList");
        }
        if (showAll() || isListMapUsed || inOnBindCustomViewEvent) {
            logicEditorActivity.a(logicEditorActivity.getString(R.string.palette_section_list_map), getTitleBgColor(logicEditorActivity));
            logicEditorActivity.a("b", "containListMap");
            logicEditorActivity.a("s", "getAtListMap");
            if (showBuiltIn()) {
                logicEditorActivity.a("a", "getMapAtPosListmap");
            }
            logicEditorActivity.a(" ", "addListMap");
            logicEditorActivity.a(" ", "insertListMap");
            logicEditorActivity.a(" ", "setListMap");
            logicEditorActivity.a(" ", "setMapAtPosListmap");
        }
        if (showAll() || isListMapUsed) {
            logicEditorActivity.a(" ", "addMapToList");
            logicEditorActivity.a(" ", "insertMapToList");
            logicEditorActivity.a(" ", "getMapInList");
            logicEditorActivity.a(" ", "deleteMapFromListmap");
            logicEditorActivity.a(" ", "sortListmap");
        }
        if (showAll()
                || isListMapUsed
                || isListStrUsed
                || isListNumUsed
                || inOnBindCustomViewEvent
                || inOnFilesPickedEvent) {
            logicEditorActivity.a(logicEditorActivity.getString(R.string.palette_section_general), getTitleBgColor(logicEditorActivity));
            logicEditorActivity.a(" ", "listAddAll");
            logicEditorActivity.a("d", "lengthList");
            logicEditorActivity.a(" ", "deleteList");
            logicEditorActivity.a(" ", "clearList");
            logicEditorActivity.a(" ", "reverseList");
            if (showBuiltIn()) {
                logicEditorActivity.a(" ", "shuffleList");
                logicEditorActivity.a(" ", "swapInList");
            }
        }
    }

    public static void primaryBlocksC(LogicEditorActivity logicEditorActivity) {
        logicEditorActivity.a("c", "repeat");
        if (showBuiltIn()) {
            logicEditorActivity.a("c", "repeatKnownNum");
            logicEditorActivity.a("c", "RepeatKnownNumDescending");
        }
        logicEditorActivity.a("c", "forever");
        if (showBuiltIn()) {
            logicEditorActivity.a("c", "whileLoop");
        }
        logicEditorActivity.a("c", "if");
        logicEditorActivity.a("e", "ifElse");
        if (showBuiltIn()) {
            logicEditorActivity.a("b", "instanceOfOperator");
            logicEditorActivity.a("b", "isEmpty");
            logicEditorActivity.a("c", "switchStr");
            logicEditorActivity.a(" ", "caseStrAnd");
            logicEditorActivity.a("c", "caseStr");
            logicEditorActivity.a("c", "switchNum");
            logicEditorActivity.a(" ", "caseNumAnd");
            logicEditorActivity.a("c", "caseNum");
            logicEditorActivity.a("c", "defaultSwitch");
            logicEditorActivity.a("e", "tryCatch");
            logicEditorActivity.a("s", "ternaryString");
            logicEditorActivity.a("d", "ternaryNumber");
            logicEditorActivity.a("f", "returnString");
            logicEditorActivity.a("f", "returnNumber");
            logicEditorActivity.a("f", "returnBoolean");
            logicEditorActivity.a("f", "returnMap");
            logicEditorActivity.a("f", "returnListStr");
            logicEditorActivity.a("f", "returnListMap");
            logicEditorActivity.a("f", "returnView");
            logicEditorActivity.a("f", "break");
            logicEditorActivity.a("f", "continue");
        }
    }

    public static void primaryBlocksD(LogicEditorActivity logicEditorActivity) {
        logicEditorActivity.a("b", "true");
        logicEditorActivity.a("b", "false");
        logicEditorActivity.a("b", "<");
        logicEditorActivity.a("b", "=");
        logicEditorActivity.a("b", ">");
        logicEditorActivity.a("b", "&&");
        logicEditorActivity.a("b", "||");
        logicEditorActivity.a("b", "not");
        logicEditorActivity.a("d", "+");
        logicEditorActivity.a("d", "-");
        logicEditorActivity.a("d", "*");
        logicEditorActivity.a("d", "/");
        logicEditorActivity.a("d", "%");
        logicEditorActivity.a("d", "random");
        logicEditorActivity.a("d", "stringLength");
        logicEditorActivity.a("s", "stringJoin");
        logicEditorActivity.a("d", "stringIndex");
        logicEditorActivity.a("d", "stringLastIndex");
        logicEditorActivity.a("s", "stringSub");
        if (showBuiltIn()) {
            logicEditorActivity.a("s", "stringSubSingle");
        }
        logicEditorActivity.a("b", "stringEquals");
        logicEditorActivity.a("b", "stringContains");
        if (showBuiltIn()) {
            logicEditorActivity.a("b", "stringMatches");
        }
        logicEditorActivity.a("s", "stringReplace");
        if (showBuiltIn()) {
            logicEditorActivity.a("s", "stringReplaceFirst");
            logicEditorActivity.a("s", "stringReplaceAll");
            logicEditorActivity.a("s", "reverse");
            logicEditorActivity.a("s", "html");
        }
        logicEditorActivity.a("s", "trim");
        logicEditorActivity.a("s", "toUpperCase");
        logicEditorActivity.a("s", "toLowerCase");
        logicEditorActivity.a("d", "toNumber");
        logicEditorActivity.a("d", "strParseInteger");
        logicEditorActivity.a("d", "toHashCode");
        logicEditorActivity.a("s", "toString");
        logicEditorActivity.a("s", "toStringWithDecimal");
        logicEditorActivity.a("s", "toStringFormat");
        logicEditorActivity.a(" ", "strToMap");
        logicEditorActivity.a("s", "mapToStr");
        logicEditorActivity.a(" ", "strToListMap");
        logicEditorActivity.a("s", "listMapToStr");
        if (showBuiltIn()) {
            logicEditorActivity.a(" ", "GsonStringToListString");
            logicEditorActivity.a(" ", "GsonStringToListNumber");
            logicEditorActivity.a("s", "GsonListTojsonString");
            logicEditorActivity.a(" ", "stringSplitToList");
        }
        logicEditorActivity.a(logicEditorActivity.getString(R.string.palette_section_add_source), getTitleBgColor(logicEditorActivity));
        logicEditorActivity.a(" ", "addSourceDirectly");
        logicEditorActivity.a("b", "asdBoolean");
        logicEditorActivity.a("d", "asdNumber");
        logicEditorActivity.a("s", "asdString");
    }

    private static @ColorInt int getTitleBgColor(LogicEditorActivity logicEditorActivity) {
        return ThemeUtils.getColor(logicEditorActivity, ThemeUtils.isDarkThemeEnabled(logicEditorActivity) ? R.attr.colorSurfaceContainerHigh : R.attr.colorSurfaceInverse);
    }
}
