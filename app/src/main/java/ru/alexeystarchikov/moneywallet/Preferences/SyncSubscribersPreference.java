package ru.alexeystarchikov.moneywallet.Preferences;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.preference.DialogPreference;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.SparseBooleanArray;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.R;

public class SyncSubscribersPreference extends DialogPreference {

    public SyncSubscribersPreference(Context context, AttributeSet attrs) {
        super(context, attrs);

        setDialogLayoutResource(R.layout.dialog_pref_sync);
    }

    private List<String> mSubscribers = new ArrayList<>();
    private SparseBooleanArray mCheckedItems;
    private String mDeviceName;

    public String getValue() {
        return getPersistedString("");
    }

    public void setDeviceName(String value) {
        mDeviceName = value;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        if (which == DialogInterface.BUTTON_POSITIVE) {
            List<String> items = new ArrayList<>();
            for (int i = 0; i < mCheckedItems.size(); ++i) {
                if (mCheckedItems.valueAt(i)) {
                    items.add(mSubscribers.get(i));
                }
            }
            String value = TextUtils.join(",", items);
            persistString(value);
        }
        super.onClick(dialog, which);
    }

    private List<String> getItems() {
        String value = getPersistedString("");
        List<String> list = new ArrayList<>();
        Collections.addAll(list, TextUtils.split(value, ","));
        return list;
    }

    @Override
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_multiple_choice);
        OneDriveClientWrapper.getInstance((Activity) getContext())
                .getSubscribers()
                .subscribe(
                        x -> {
                            if (!x.equals(mDeviceName)) {
                                mSubscribers.add(x);
                                adapter.add(x);
                            }
                        },
                        error -> {
                            view.findViewById(R.id.sync_dialog_progressBar).setVisibility(View.GONE);
                        },
                        () -> {
                            ListView listView = view.findViewById(R.id.sync_dialog_subscribers_list);
                            listView.setAdapter(adapter);
                            for (String item : getItems()) {
                                int pos = mSubscribers.indexOf(item);
                                if (pos > -1) {
                                    listView.setItemChecked(pos, true);
                                }
                            }
                            mCheckedItems = listView.getCheckedItemPositions();
                            listView.setOnItemClickListener((adapterView, v, position, id) -> {
                                mCheckedItems = listView.getCheckedItemPositions();
                            });

                            view.findViewById(R.id.sync_dialog_progressBar).setVisibility(View.GONE);
                        }
                );
    }

}
