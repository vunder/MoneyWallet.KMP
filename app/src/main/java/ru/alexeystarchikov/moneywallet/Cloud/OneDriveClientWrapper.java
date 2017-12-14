package ru.alexeystarchikov.moneywallet.Cloud;

import android.app.Activity;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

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

public class OneDriveClientWrapper {

    public interface ListSubscribersListener {
        void onListSubscribers(List<String> subscribers);
    }

    public interface RegisterListener {
        void onRegister();
    }

    private Activity mActivity;
    private boolean initialized;
    private IOneDriveClient mClient;
    private String mDeviceName;
    private ListSubscribersListener mListSubscribersListener;
    private RegisterListener mRegisterListener;

    private static final String FIELD_DEVICE_NAME = OneDriveClientWrapper.class.getName() + ".DeviceName";

    public OneDriveClientWrapper(Activity activity) {
        this.mActivity = activity;
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(mActivity);
        mDeviceName = sharedPreferences.getString(FIELD_DEVICE_NAME, "");
    }

    public void setListSubscribersListener(ListSubscribersListener listener) {
        mListSubscribersListener = listener;
    }

    public void setRegisterListener(RegisterListener listener) {
        mRegisterListener = listener;
    }

    public void listSubscribers() {
        ICallback<Item> endFolder = new ICallback<Item>() {
            @Override
            public void success(Item item) {
                mClient
                    .getDrive()
                    .getItems(item.id)
                    .getChildren()
                    .buildRequest()
                    .get(new ICallback<IItemCollectionPage>() {
                        @Override
                        public void success(IItemCollectionPage iItemCollectionPage) {
                            if (mListSubscribersListener != null) {
                                List<String> list = new ArrayList<>();
                                for (Item item : iItemCollectionPage.getCurrentPage()) {
                                    list.add(item.name);
                                }
                                mListSubscribersListener.onListSubscribers(list);
                            }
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
                mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").getItemWithPath("Synchronization").buildRequest().post(sItem, endFolder);
            }
        };

        ICallback<Item> mwFolder = new ICallback<Item>() {
            @Override
            public void success(Item item) {
                mClient.getDrive().getItems(item.id).getItemWithPath("Synchronization").buildRequest().get(syncFolder);
            }

            @Override
            public void failure(ClientException ex) {
                Item mwItem = new Item();
                mwItem.name = "MoneyWallet";
                mwItem.folder = new Folder();
                mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().post(mwItem);
            }
        };

        if (mClient == null) {
            new OneDriveClient.Builder()
                    .fromConfig(oneDriveConfig)
                    .loginAndBuildClient(mActivity, new ICallback<IOneDriveClient>() {
                        @Override
                        public void success(IOneDriveClient oneDriveClient) {
                            mClient = oneDriveClient;
                            mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
                        }

                        @Override
                        public void failure(ClientException ex) {

                        }
                    });
        } else {
            mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
        }
    }

    private void unregister() {

    }

    public void register(String deviceName) {
        mDeviceName = deviceName;

        ICallback<Item> endFolder = new ICallback<Item>() {
            @Override
            public void success(Item item) {
                Item dItem = new Item();
                dItem.name = mDeviceName;
                dItem.folder = new Folder();
                mClient
                        .getDrive()
                        .getItems(item.id)
                        .buildRequest()
                        .post(dItem, new ICallback<Item>() {
                            @Override
                            public void success(Item item) {
                                PreferenceManager.getDefaultSharedPreferences(mActivity)
                                        .edit()
                                        .putString(FIELD_DEVICE_NAME, mDeviceName)
                                        .commit();
                                if (mRegisterListener != null)
                                    mRegisterListener.onRegister();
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
                mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").getItemWithPath("Synchronization").buildRequest().post(sItem, endFolder);
            }
        };

        ICallback<Item> mwFolder = new ICallback<Item>() {
            @Override
            public void success(Item item) {
                mClient.getDrive().getItems(item.id).getItemWithPath("Synchronization").buildRequest().get(syncFolder);
            }

            @Override
            public void failure(ClientException ex) {
                Item mwItem = new Item();
                mwItem.name = "MoneyWallet";
                mwItem.folder = new Folder();
                mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().post(mwItem);
            }
        };

        if (mClient == null) {
            new OneDriveClient.Builder()
                    .fromConfig(oneDriveConfig)
                    .loginAndBuildClient(mActivity, new ICallback<IOneDriveClient>() {
                        @Override
                        public void success(IOneDriveClient oneDriveClient) {
                            mClient = oneDriveClient;
                            mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
                        }

                        @Override
                        public void failure(ClientException ex) {

                        }
                    });
        } else {
            mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
        }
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
