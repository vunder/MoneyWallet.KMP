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
import android.widget.Toast;

import com.onedrive.sdk.authentication.MSAAuthenticator;
import com.onedrive.sdk.concurrency.ICallback;
import com.onedrive.sdk.core.ClientException;
import com.onedrive.sdk.core.DefaultClientConfig;
import com.onedrive.sdk.core.IClientConfig;
import com.onedrive.sdk.extensions.Folder;
import com.onedrive.sdk.extensions.IItemCollectionPage;
import com.onedrive.sdk.extensions.IOneDriveClient;
import com.onedrive.sdk.extensions.Item;
import com.onedrive.sdk.extensions.OneDriveClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import ru.alexeystarchikov.moneywallet.R;

public class SyncSubscribersPreference extends DialogPreference {

    public SyncSubscribersPreference(Context context, AttributeSet attrs) {
        super(context, attrs);

        setDialogLayoutResource(R.layout.dialog_pref_sync);
    }

    private List<String> subscribers = new ArrayList<>();
    private SparseBooleanArray checkedItems;
    private String deviceName;

    public String getValue() {
        return getPersistedString("");
    }

    public void setDeviceName(String value) {
        deviceName = value;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        if (which == DialogInterface.BUTTON_POSITIVE) {
            List<String> items = new ArrayList<>();
            for (int i = 0; i < checkedItems.size(); ++i) {
                if (checkedItems.valueAt(i)) {
                    items.add(subscribers.get(i));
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

        new OneDriveClient.Builder()
                .fromConfig(oneDriveConfig)
                .loginAndBuildClient((Activity) getContext(), new ICallback<IOneDriveClient>() {
                    @Override
                    public void success(IOneDriveClient oneDriveClient) {

                        ICallback<Item> endFolder = new ICallback<Item>() {
                            @Override
                            public void success(Item item) {
                                oneDriveClient
                                        .getDrive()
                                        .getItems(item.id)
                                        .getChildren()
                                        .buildRequest()
                                        .get(new ICallback<IItemCollectionPage>() {
                                            @Override
                                            public void success(IItemCollectionPage iItemCollectionPage) {
                                                ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_multiple_choice);
                                                for (Item item : iItemCollectionPage.getCurrentPage()) {
                                                    if (!item.name.equals(deviceName)) {
                                                        subscribers.add(item.name);
                                                        adapter.add(item.name);
                                                    }
                                                }

                                                ListView listView = view.findViewById(R.id.sync_dialog_subscribers_list);
                                                listView.setAdapter(adapter);
                                                for (String item : getItems()) {
                                                    int pos = subscribers.indexOf(item);
                                                    if (pos > -1) {
                                                        listView.setItemChecked(pos, true);
                                                    }
                                                }
                                                checkedItems = listView.getCheckedItemPositions();
                                                listView.setOnItemClickListener((adapterView, view, position, id) -> {
                                                    checkedItems = listView.getCheckedItemPositions();
                                                });

                                                view.findViewById(R.id.sync_dialog_progressBar).setVisibility(View.GONE);
                                            }

                                            @Override
                                            public void failure(ClientException ex) {

                                            }
                                        });
                            }

                            @Override
                            public void failure(ClientException ex) {

                            }
                        };

                        ICallback<Item> syncFolder = new ICallback<Item>() {
                            @Override
                            public void success(Item item) {
                                endFolder.success(item);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                Item sItem = new Item();
                                sItem.name = "Synchronization";
                                sItem.folder = new Folder();
                                oneDriveClient.getDrive().getRoot().getItemWithPath("MoneyWallet").getItemWithPath("Synchronization").buildRequest().post(sItem, endFolder);
                            }
                        };

                        ICallback<Item> mwFolder = new ICallback<Item>() {
                            @Override
                            public void success(Item item) {
                                oneDriveClient.getDrive().getItems(item.id).getItemWithPath("Synchronization").buildRequest().get(syncFolder);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                Item mwItem = new Item();
                                mwItem.name = "MoneyWallet";
                                mwItem.folder = new Folder();
                                oneDriveClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().post(mwItem);
                            }
                        };

                        oneDriveClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
                    }

                    @Override
                    public void failure(ClientException ex) {

                    }
                });
    }

    private final MSAAuthenticator msaAuthenticator = new MSAAuthenticator() {
        @Override
        public String getClientId() {
            return "000000004C0CA55A";
        }

        @Override
        public String[] getScopes() {
            return new String[] { "offline_access", "onedrive.readwrite" };
        }
    };

    private final IClientConfig oneDriveConfig = DefaultClientConfig.createWithAuthenticator(msaAuthenticator);

}
