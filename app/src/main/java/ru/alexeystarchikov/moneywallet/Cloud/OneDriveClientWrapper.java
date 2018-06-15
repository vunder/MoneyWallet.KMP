package ru.alexeystarchikov.moneywallet.Cloud;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.preference.PreferenceManager;

import com.onedrive.sdk.authentication.AuthorizationInterceptor;
import com.onedrive.sdk.authentication.IAccountInfo;
import com.onedrive.sdk.authentication.MSAAuthenticator;
import com.onedrive.sdk.concurrency.DefaultExecutors;
import com.onedrive.sdk.concurrency.ICallback;
import com.onedrive.sdk.concurrency.IExecutors;
import com.onedrive.sdk.concurrency.IProgressCallback;
import com.onedrive.sdk.core.ClientException;
import com.onedrive.sdk.core.DefaultClientConfig;
import com.onedrive.sdk.core.IClientConfig;
import com.onedrive.sdk.core.OneDriveErrorCodes;
import com.onedrive.sdk.extensions.Folder;
import com.onedrive.sdk.extensions.IItemCollectionPage;
import com.onedrive.sdk.extensions.IOneDriveClient;
import com.onedrive.sdk.extensions.Item;
import com.onedrive.sdk.extensions.OneDriveClient;
import com.onedrive.sdk.http.DefaultHttpProvider;
import com.onedrive.sdk.logger.DefaultLogger;
import com.onedrive.sdk.logger.ILogger;
import com.onedrive.sdk.serializer.DefaultSerializer;

import org.jetbrains.annotations.NotNull;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import io.reactivex.Completable;
import io.reactivex.Observable;
import io.reactivex.Single;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;

public class OneDriveClientWrapper {

    public interface RegisterListener {
        void onRegister(boolean success);
    }

    private App mApp;
    private boolean mRegistered;
    private IOneDriveClient mClient;
    private String mDeviceName;

    private static final String FIELD_DEVICE_NAME = OneDriveClientWrapper.class.getName() + ".DeviceName";
    private static final String FIELD_REGISTERED = OneDriveClientWrapper.class.getName() + ".Registered";

    public OneDriveClientWrapper(App app) {
        mApp = app;
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(mApp.getActivity());
        mDeviceName = sharedPreferences.getString(FIELD_DEVICE_NAME, sharedPreferences.getString("sync_device_name", ""));
        mRegistered = sharedPreferences.getBoolean(FIELD_REGISTERED, false);
    }

    public Single<Boolean> init() {
        return Single.create(source -> {
            if (mClient == null) {
                new OneDriveClient.Builder()
                        .fromConfig(mOneDriveConfig)
                        .loginAndBuildClient(mApp.getActivity(), new ICallback<IOneDriveClient>() {
                            @Override
                            public void success(IOneDriveClient oneDriveClient) {
                                mClient = oneDriveClient;
                                source.onSuccess(true);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                mClient = null;
                                //source.onError(ex);
                                source.onSuccess(false);
                            }
                        });
            } else {
                if (mClient.getAuthenticator().getAccountInfo().isExpired()) {
                    mClient.getAuthenticator().loginSilent(new ICallback<IAccountInfo>() {
                        @Override
                        public void success(IAccountInfo iAccountInfo) {
                            source.onSuccess(true);
                        }

                        @Override
                        public void failure(ClientException ex) {
                            mClient = null;
                            //source.onError(ex);
                            source.onSuccess(false);
                        }
                    });
                } else {
                    source.onSuccess(true);
                }
            }
        });
    }

    public Observable<String> getSubscribers() {
        return Observable.create(o -> {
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
                                    //List<String> list = new ArrayList<>();
                                    for (Item item : iItemCollectionPage.getCurrentPage()) {
                                        //list.add(item.name);
                                        o.onNext(item.name);
                                    }
                                    if (iItemCollectionPage.getNextPage() != null) {
                                        iItemCollectionPage.getNextPage().buildRequest().get(this);
                                    } else {
                                        o.onComplete();
                                    }
                                }

                                @Override
                                public void failure(ClientException ex) {
                                    o.onError(ex);
                                }
                            });
                }

                @Override
                public void failure(ClientException ex) {
                    o.onError(ex);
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
                        .fromConfig(mOneDriveConfig)
                        .loginAndBuildClient(mApp.getActivity(), new ICallback<IOneDriveClient>() {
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
        });//.subscribeOn(Schedulers.io()).observeOn(AndroidSchedulers.mainThread());
    }

    public void unregister(String deviceName, @NotNull RegisterListener registerListener) {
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
                                for (Item item : iItemCollectionPage.getCurrentPage()) {
                                    if (item.name.equals(deviceName)) {
                                        mClient
                                                .getDrive()
                                                .getItems(item.id)
                                                .buildRequest()
                                                .delete(new ICallback<Void>() {
                                                    @Override
                                                    public void success(Void aVoid) {
                                                        mRegistered = false;
                                                        PreferenceManager.getDefaultSharedPreferences(mApp.getActivity())
                                                                .edit()
                                                                .putBoolean(FIELD_REGISTERED, mRegistered)
                                                                .apply();
                                                        registerListener.onRegister(true);
                                                    }

                                                    @Override
                                                    public void failure(ClientException ex) {
                                                        registerListener.onRegister(false);
                                                    }
                                                });
                                        break;
                                    }
                                }
                            }

                            @Override
                            public void failure(ClientException ex) {
                                registerListener.onRegister(false);
                            }
                        });
            }

            @Override
            public void failure(ClientException ex) {
                registerListener.onRegister(false);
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
                    .fromConfig(mOneDriveConfig)
                    .loginAndBuildClient(mApp.getActivity(), new ICallback<IOneDriveClient>() {
                        @Override
                        public void success(IOneDriveClient oneDriveClient) {
                            mClient = oneDriveClient;
                            mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
                        }

                        @Override
                        public void failure(ClientException ex) {
                            registerListener.onRegister(false);
                        }
                    });
        } else {
            mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
        }
    }

    private void doRegister(String deviceName, @NotNull RegisterListener registerListener) {
        ICallback<Item> endFolder = new ICallback<Item>() {
            @Override
            public void success(Item item) {
                Item dItem = new Item();
                dItem.name = deviceName;
                dItem.folder = new Folder();
                mClient
                        .getDrive()
                        .getItems(item.id)
                        .getChildren()
                        .buildRequest()
                        .post(dItem, new ICallback<Item>() {
                            @Override
                            public void success(Item item) {
                                mDeviceName = deviceName;
                                mRegistered = true;
                                PreferenceManager.getDefaultSharedPreferences(mApp.getActivity())
                                        .edit()
                                        .putString(FIELD_DEVICE_NAME, mDeviceName)
                                        .putBoolean(FIELD_REGISTERED, mRegistered)
                                        .apply();
                                registerListener.onRegister(true);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                registerListener.onRegister(false);
                            }
                        });
            }

            @Override
            public void failure(ClientException ex) {
                registerListener.onRegister(false);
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
                    .fromConfig(mOneDriveConfig)
                    .loginAndBuildClient(mApp.getActivity(), new ICallback<IOneDriveClient>() {
                        @Override
                        public void success(IOneDriveClient oneDriveClient) {
                            mClient = oneDriveClient;
                            mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
                        }

                        @Override
                        public void failure(ClientException ex) {
                            registerListener.onRegister(false);
                        }
                    });
        } else {
            mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
        }
    }

    public void register(String deviceName, @NotNull RegisterListener registerListener) {
        if (mRegistered && !mDeviceName.equals(deviceName)) {
            unregister(mDeviceName, (success) -> {
                if (success) {
                    doRegister(deviceName, registerListener);
                } else  {
                    registerListener.onRegister(false);
                }
            });
        } else {
            doRegister(deviceName, registerListener);
        }
    }

    private Single<Item> createSubscriberFolder(String subscriber) {
        return Single.create(o -> mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(new ICallback<Item>() {
            @Override
            public void success(Item mwItem) {
                mClient.getDrive().getItems(mwItem.id).getItemWithPath("Synchronization").buildRequest().get(new ICallback<Item>() {
                    @Override
                    public void success(Item syncItem) {
                        mClient.getDrive().getItems(syncItem.id).getChildren(subscriber).buildRequest().get(new ICallback<Item>() {
                            @Override
                            public void success(Item item) {
                                o.onSuccess(item);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                                    Item newItem = new Item();
                                    newItem.name = subscriber;
                                    newItem.folder = new Folder();
                                    mClient.getDrive().getItems(syncItem.id).getChildren().buildRequest().post(newItem, this);
                                } else {
                                    o.onError(ex);
                                }
                            }
                        });
                    }

                    @Override
                    public void failure(ClientException ex) {
                        if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                            Item newItem = new Item();
                            newItem.name = "Synchronization";
                            newItem.folder = new Folder();
                            mClient.getDrive().getItems(mwItem.id).getChildren().buildRequest().post(newItem, this);
                        } else {
                            o.onError(ex);
                        }
                    }
                });
            }

            @Override
            public void failure(ClientException ex) {
                if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                    Item newItem = new Item();
                    newItem.name = "MoneyWallet";
                    newItem.folder = new Folder();
                    mClient.getDrive().getRoot().getChildren().buildRequest().post(newItem, this);
                } else {
                    o.onError(ex);
                }
            }
        }));
    }

    private Single<Item> createBackupFolder() {
        return Single.create(o -> mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(new ICallback<Item>() {
            @Override
            public void success(Item mwItem) {
                mClient.getDrive().getItems(mwItem.id).getItemWithPath("Backup").buildRequest().get(new ICallback<Item>() {
                    @Override
                    public void success(Item syncItem) {
                        o.onSuccess(syncItem);
                    }

                    @Override
                    public void failure(ClientException ex) {
                        if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                            Item newItem = new Item();
                            newItem.name = "Backup";
                            newItem.folder = new Folder();
                            mClient.getDrive().getItems(mwItem.id).getChildren().buildRequest().post(newItem, this);
                        } else {
                            o.onError(ex);
                        }
                    }
                });
            }

            @Override
            public void failure(ClientException ex) {
                if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                    Item newItem = new Item();
                    newItem.name = "MoneyWallet";
                    newItem.folder = new Folder();
                    mClient.getDrive().getRoot().getChildren().buildRequest().post(newItem, this);
                } else {
                    o.onError(ex);
                }
            }
        }));
    }

    public Completable sendTransaction(String subscriber, String filename, byte[] content) {
        return Completable.create(o -> {
            String path = String.format("MoneyWallet/Synchronization/%s", subscriber);
            ICallback<Item> folderCallback = new ICallback<Item>() {
                @Override
                public void success(Item item) {
                    mClient
                            .getDrive()
                            .getItems(item.id)
                            .getChildren()
                            .byId(filename)
                            .getContent()
                            .buildRequest()
                            .put(content, new ICallback<Item>() {
                                @Override
                                public void success(Item item) {
                                    o.onComplete();
                                }

                                @Override
                                public void failure(ClientException ex) {
                                    o.onError(ex);
                                }
                            });
                }

                @Override
                public void failure(ClientException ex) {
                    if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                        createSubscriberFolder(subscriber).subscribe(this::success);
                    } else {
                        o.onError(ex);
                    }
                }
            };
            if (mClient == null) {
                new OneDriveClient.Builder()
                        .fromConfig(mOneDriveConfig)
                        .loginAndBuildClient(mApp.getActivity(), new ICallback<IOneDriveClient>() {
                            @Override
                            public void success(IOneDriveClient oneDriveClient) {
                                mClient = oneDriveClient;
                                mClient.getDrive().getRoot().getItemWithPath(path).buildRequest().get(folderCallback);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                o.onError(ex);
                            }
                        });
            } else {
                mClient.getDrive().getRoot().getItemWithPath(path).buildRequest().get(folderCallback);
            }
        });
    }

    public Observable<byte[]> getTransactions(String subscriber) {
        return Observable.create(o -> {
            String path = String.format("MoneyWallet/Synchronization/%s", subscriber);
            ICallback<IItemCollectionPage> itemsCallback = new ICallback<IItemCollectionPage>() {
                @Override
                public void success(IItemCollectionPage collection) {
                    for (Item item : collection.getCurrentPage()) {
                        o.onNext(item);
                    }
                    if (collection.getNextPage() != null) {
                        collection.getNextPage().buildRequest().get(this);
                    } else {
                        o.onComplete();
                    }
                }

                @Override
                public void failure(ClientException ex) {
                    o.onError(ex);
                }
            };
            if (mClient == null) {
                new OneDriveClient.Builder()
                        .fromConfig(mOneDriveConfig)
                        .loginAndBuildClient(mApp.getActivity(), new ICallback<IOneDriveClient>() {
                            @Override
                            public void success(IOneDriveClient oneDriveClient) {
                                mClient = oneDriveClient;
                                mClient
                                        .getDrive()
                                        .getRoot()
                                        .getItemWithPath(path)
                                        .getChildren()
                                        .buildRequest()
                                        .get(itemsCallback);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                o.onError(ex);
                            }
                        });
            } else {
                mClient
                        .getDrive()
                        .getRoot()
                        .getItemWithPath(path)
                        .getChildren()
                        .buildRequest()
                        .get(itemsCallback);
            }
        })
                .subscribeOn(Schedulers.io())
                .observeOn(Schedulers.io())
                .concatMap(itemId -> Observable.create(o -> mClient
                        .getDrive()
                        .getItems(((Item)itemId).id)
                        .getContent()
                        .buildRequest()
                        .get(new ICallback<InputStream>() {
                            @Override
                            public void success(InputStream inputStream) {
                                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                                int nRead;
                                byte[] data = new byte[16384];
                                try {
                                    while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
                                        buffer.write(data, 0, nRead);
                                    }
                                    buffer.flush();
                                    mClient.getDrive().getItems(((Item)itemId).id).buildRequest().delete(new ICallback<Void>() {
                                        @Override
                                        public void success(Void aVoid) {
                                            o.onNext(buffer.toByteArray());
                                            o.onComplete();
                                        }

                                        @Override
                                        public void failure(ClientException ex) {
                                            o.onError(ex);
                                        }
                                    });
                                } catch (IOException e) {
                                    o.onError(e);
                                }
                            }

                            @Override
                            public void failure(ClientException ex) {
                                o.onError(ex);
                            }
                        })));
    }

    public boolean isNetworkEnabled() {
        ConnectivityManager cm = (ConnectivityManager)mApp.getActivity().getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            boolean useWiFi = PreferenceManager.getDefaultSharedPreferences(mApp.getActivity()).getBoolean("sync_use_wifi_only", false);
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.isConnected() && (!useWiFi || activeNetwork.getType() == ConnectivityManager.TYPE_WIFI);
        }
        return false;
    }

    public Single<Boolean> isInitialized() {
        ILogger logger = new DefaultLogger();
        IExecutors executors = new DefaultExecutors(logger);
        mMsaAuthenticator.init(
                executors,
                new DefaultHttpProvider(new DefaultSerializer(logger), new AuthorizationInterceptor(mMsaAuthenticator, logger), executors, logger),
                mApp.getActivity(),
                logger
        );
        return Single.create(source -> {
            if (mMsaAuthenticator.getAccountInfo() != null && !mMsaAuthenticator.getAccountInfo().isExpired()) {
                source.onSuccess(true);
            } else {
                mMsaAuthenticator.loginSilent(new ICallback<IAccountInfo>() {
                    @Override
                    public void success(IAccountInfo iAccountInfo) {
                        source.onSuccess(iAccountInfo != null && !iAccountInfo.isExpired());
                    }

                    @Override
                    public void failure(ClientException ex) {
                        source.onSuccess(false);
                    }
                });
            }
        }).subscribeOn(Schedulers.io()).observeOn(AndroidSchedulers.mainThread()).map(x -> (Boolean)x);
    }

    public boolean isSyncEnabled() {
        Activity activity = mApp.getActivity();
        if (activity != null) {
            Context context = activity.getApplicationContext();
            if (context != null) {
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
                if (preferences != null) {
                    return preferences.getBoolean("sync_enabled", false);
                }
            }
        }
        return false;
//        return PreferenceManager.getDefaultSharedPreferences(mApp.getActivity().getApplicationContext())
//                .getBoolean("sync_enabled", false);
    }

    /**
     * Send database backup file
     * @param content
     * Bytes to end
     * @param filename
     * Desired filename
     * @return
     * Upload progress 0-100
     */
    public Observable<Integer> sendBackup(byte[] content, String filename) {
        return Observable.<Integer>create(o -> {
            String path = "MoneyWallet/Backup";
            ICallback<Item> folderCallback = new ICallback<Item>() {
                @Override
                public void success(Item item) {
                    mClient
                            .getDrive()
                            .getItems(item.id)
                            .getChildren()
                            .byId(filename)
                            .getContent()
                            .buildRequest()
                            .put(content, new IProgressCallback<Item>() {
                                @Override
                                public void progress(long current, long max) {
                                    o.onNext((int)(current / (double)max * 100));
                                }

                                @Override
                                public void success(Item item) {
                                    o.onComplete();
                                }

                                @Override
                                public void failure(ClientException ex) {
                                    o.onError(ex);
                                }
                            });
                }

                @Override
                public void failure(ClientException ex) {
                    if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                        createBackupFolder().subscribe(this::success);
                    } else {
                        o.onError(ex);
                    }
                }
            };
            if (mClient == null) {
                new OneDriveClient.Builder()
                        .fromConfig(mOneDriveConfig)
                        .loginAndBuildClient(mApp.getActivity(), new ICallback<IOneDriveClient>() {
                            @Override
                            public void success(IOneDriveClient oneDriveClient) {
                                mClient = oneDriveClient;
                                mClient.getDrive().getRoot().getItemWithPath(path).buildRequest().get(folderCallback);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                o.onError(ex);
                            }
                        });
            } else {
                mClient.getDrive().getRoot().getItemWithPath(path).buildRequest().get(folderCallback);
            }
        }).distinctUntilChanged();
    }

    private final MSAAuthenticator mMsaAuthenticator = new MSAAuthenticator() {
        @Override
        public String getClientId() {
            return "000000004C0CA55A";
        }

        @Override
        public String[] getScopes() {
            return new String[] { "offline_access", "onedrive.readwrite" };
        }
    };

    private final IClientConfig mOneDriveConfig = DefaultClientConfig.createWithAuthenticator(mMsaAuthenticator);

}
