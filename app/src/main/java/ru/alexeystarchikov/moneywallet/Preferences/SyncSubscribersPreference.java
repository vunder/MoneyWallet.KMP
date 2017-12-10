package ru.alexeystarchikov.moneywallet.Preferences;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.preference.DialogPreference;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.SparseBooleanArray;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;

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
import java.util.List;

import ru.alexeystarchikov.moneywallet.R;

public class SyncSubscribersPreference extends DialogPreference {

    public SyncSubscribersPreference(Context context, AttributeSet attrs) {
        super(context, attrs);

        setDialogLayoutResource(R.layout.dialog_pref_sync);
    }

    private List<String> mSubscribers = new ArrayList<>();
    private SparseBooleanArray mCheckedItems;

    public String getValue() {
        return getPersistedString("");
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
        for (String item : TextUtils.split(value, ",")) {
            list.add(item);
        }
        return list;
    }

    @Override
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);

        SyncSubscribersPreference pref = this;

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
                                                ArrayAdapter<String> adapter = new ArrayAdapter<String>(getContext(), android.R.layout.simple_list_item_multiple_choice);
                                                for (Item item : iItemCollectionPage.getCurrentPage()) {
                                                    mSubscribers.add(item.name);
                                                    adapter.add(item.name);
                                                }

                                                ListView listView = view.findViewById(R.id.sync_dialog_subscribers_list);
                                                listView.setAdapter(adapter);
                                                for (String item : getItems()) {
                                                    int pos = mSubscribers.indexOf(item);
                                                    if (pos > -1) {
                                                        listView.setItemChecked(pos, true);
                                                    }
                                                }
                                                mCheckedItems = listView.getCheckedItemPositions();
                                                listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                                                    @Override
                                                    public void onItemClick(AdapterView<?> adapterView, View view, int position, long id) {
                                                        mCheckedItems = listView.getCheckedItemPositions();
                                                    }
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

    final MSAAuthenticator msaAuthenticator = new MSAAuthenticator() {
        @Override
        public String getClientId() {
            return "000000004C0CA55A";
        }

        @Override
        public String[] getScopes() {
            return new String[] { "offline_access", "onedrive.readwrite" };
        }
    };

    final IClientConfig oneDriveConfig = DefaultClientConfig.createWithAuthenticator(msaAuthenticator);

}
