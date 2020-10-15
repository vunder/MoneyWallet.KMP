package ru.alexeystarchikov.moneywallet.Cloud;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.AsyncTask;
import android.util.Log;
import android.widget.Toast;

import androidx.preference.PreferenceManager;

import com.microsoft.appcenter.crashes.Crashes;
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog;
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
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.ObservableEmitter;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class OneDriveClientWrapper {

    public interface RegisterListener {
        void onRegister(boolean success);
    }

    private WeakReference<App> mApp;
    private boolean mRegistered;
    private IOneDriveClient mClient;
    private String mDeviceName;

    private SharedPreferences preferences;

    private static final String PREFERENCES_NAME = OneDriveClientWrapper.class.getName();
    private static final String FIELD_DEVICE_NAME = "DeviceName";
    private static final String FIELD_REGISTERED = "Registered";

    private static void Log(String message) {
        Log.d(OneDriveClientWrapper.class.getSimpleName(), "Thread " + Thread.currentThread().getName() + ": " + message);
    }

    public OneDriveClientWrapper(App app) {
        mApp = new WeakReference<>(app);
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(app.getActivity());
        preferences = app.getApplicationContext().getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
        if (sharedPreferences.contains(OneDriveClientWrapper.class.getName() + FIELD_DEVICE_NAME)) {
            preferences.edit()
                    .putString(FIELD_DEVICE_NAME, sharedPreferences.getString(FIELD_DEVICE_NAME, sharedPreferences.getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, "")))
                    .putBoolean(FIELD_REGISTERED, sharedPreferences.getBoolean(FIELD_REGISTERED, false))
                    .apply();
            sharedPreferences.edit()
                    .remove(OneDriveClientWrapper.class.getName() + "." + FIELD_DEVICE_NAME)
                    .remove(OneDriveClientWrapper.class.getName() + "." + FIELD_REGISTERED)
                    .apply();
        }
        mDeviceName = preferences.getString(FIELD_DEVICE_NAME, sharedPreferences.getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, ""));
        mRegistered = preferences.getBoolean(FIELD_REGISTERED, false);
    }

    private boolean mInitialising = false;

    public boolean isRegistered() {
        return mRegistered;
    }

    public Single<Boolean> init() {
        Log("init");
        mInitialising = true;
        Single<Boolean> single = Single.create(source -> {
            Log("init -> Single.create");
            if (mClient == null) {
                new OneDriveClient.Builder()
                        .fromConfig(mOneDriveConfig)
                        .loginAndBuildClient(mApp.get().getActivity(), new ICallback<IOneDriveClient>() {
                            @Override
                            public void success(IOneDriveClient oneDriveClient) {
                                Log("init -> Single.create -> new client -> success");
                                mClient = oneDriveClient;
                                source.onSuccess(true);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                Log("init -> Single.create -> new client -> failure");
                                if (!ex.isError(OneDriveErrorCodes.AuthenticationCancelled) &&
                                        (ex.getCause() == null || ex.getCause().getMessage() == null || (
                                                !ex.getCause().getMessage().contains("The user cancelled the login operation") && !ex.getCause().getMessage().contains("The user has denied access to the scope requested by the client application")
                                        )
                                        )) {
                                    logClientException(ex, "init new");
                                }
                                mClient = null;
                                //source.onError(ex);
                                source.onSuccess(false);
                            }
                        });
            } else {
                if (mClient.getAuthenticator().getAccountInfo().isExpired()) {
                    Log("init -> Single.create -> isExpired");
                    mClient.getAuthenticator().loginSilent(new ICallback<IAccountInfo>() {
                        @Override
                        public void success(IAccountInfo iAccountInfo) {
                            Log("init -> Single.create -> client -> success");
                            source.onSuccess(true);
                        }

                        @Override
                        public void failure(ClientException ex) {
                            Log("init -> Single.create -> client -> failure");
                            logClientException(ex, "init renew");
                            mClient = null;
                            //source.onError(ex);
                            source.onSuccess(false);
                        }
                    });
                } else {
                    Log("init -> Single.create -> !isExpired");
                    source.onSuccess(true);
                }
            }
        });
        return single
                .doOnSuccess(x -> mInitialising = false)
                .doOnError(x -> mInitialising = false);
    }

    public Observable<String> getSubscribers() {
        Log("getSubscribers");
        return Observable.create(o -> {
            Log("getSubscribers -> Observable.create");
            ICallback<Item> endFolder = new ICallback<Item>() {
                @Override
                public void success(Item item) {
                    Log("getSubscribers -> Observable.create (endFolder) -> success");
                    mClient
                            .getDrive()
                            .getItems(item.id)
                            .getChildren()
                            .buildRequest()
                            .get(new ICallback<IItemCollectionPage>() {
                                @Override
                                public void success(IItemCollectionPage iItemCollectionPage) {
                                    Log("getSubscribers -> Observable.create (endFolder) -> success -> getChildren -> success");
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
                                    Log("getSubscribers -> Observable.create (endFolder) -> success -> getChildren -> failure");
                                    logClientException(ex, "getSubscribers get children");
                                    o.onError(ex);
                                }
                            });
                }

                @Override
                public void failure(ClientException ex) {
                    Log("getSubscribers -> Observable.create (endFolder) -> failure");
                    logClientException(ex, "getSubscribers ");
                    o.onError(ex);
                }
            };

            ICallback<Item> syncFolder = new ICallback<Item>() {
                @Override
                public void success(Item item) {
                    Log("getSubscribers -> Observable.create (syncFolder) -> success");
                    endFolder.success(item);
                }

                @Override
                public void failure(ClientException ex) {
                    Log("getSubscribers -> Observable.create (syncFolder) -> failure (create dest folder)");
                    Item sItem = new Item();
                    sItem.name = "Synchronization";
                    sItem.folder = new Folder();
                    mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").getChildren().buildRequest().post(sItem, this);
                }
            };

            ICallback<Item> mwFolder = new ICallback<Item>() {
                @Override
                public void success(Item item) {
                    Log("getSubscribers -> Observable.create (mwFolder) -> success (get sync folder)");
                    mClient.getDrive().getItems(item.id).getItemWithPath("Synchronization").buildRequest().get(syncFolder);
                }

                @Override
                public void failure(ClientException ex) {
                    Log("getSubscribers -> Observable.create (mwFolder) -> failure (create mw folder)");
                    Item mwItem = new Item();
                    mwItem.name = "MoneyWallet";
                    mwItem.folder = new Folder();
                    mClient.getDrive().getRoot().getChildren().buildRequest().post(mwItem, this);
                }
            };

            if (mClient == null) {
                Log("getSubscribers -> Observable.create -> new client");
                new OneDriveClient.Builder()
                        .fromConfig(mOneDriveConfig)
                        .loginAndBuildClient(mApp.get().getActivity(), new ICallback<IOneDriveClient>() {
                            @Override
                            public void success(IOneDriveClient oneDriveClient) {
                                Log("getSubscribers -> Observable.create -> new client -> success (get mw folder)");
                                mClient = oneDriveClient;
                                mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                logClientException(ex, "getSubscribers new client");
                            }
                        });
            } else {
                Log("getSubscribers -> Observable.create -> client (get mw folder)");
                mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
            }
        });//.subscribeOn(Schedulers.io()).observeOn(AndroidSchedulers.mainThread());
    }

    public void unregister(String deviceName, @NotNull RegisterListener unRegisterListener) {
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
                                boolean hasFolder = false;
                                for (Item item : iItemCollectionPage.getCurrentPage()) {
                                    if (item.name.equals(deviceName)) {
                                        hasFolder = true;
                                        mClient
                                                .getDrive()
                                                .getItems(item.id)
                                                .buildRequest()
                                                .delete(new ICallback<Void>() {
                                                    @Override
                                                    public void success(Void aVoid) {
                                                        mRegistered = false;
                                                        preferences
                                                                .edit()
                                                                .putBoolean(FIELD_REGISTERED, mRegistered)
                                                                .apply();
                                                        unRegisterListener.onRegister(true);
                                                    }

                                                    @Override
                                                    public void failure(ClientException ex) {
                                                        logClientException(ex, "unregister folter removal");
                                                        unRegisterListener.onRegister(false);
                                                    }
                                                });
                                        break;
                                    }
                                }
                                if (!hasFolder) {
                                    mRegistered = false;
                                    preferences
                                            .edit()
                                            .putBoolean(FIELD_REGISTERED, mRegistered)
                                            .apply();
                                    unRegisterListener.onRegister(true);
                                }
                            }

                            @Override
                            public void failure(ClientException ex) {
                                unRegisterListener.onRegister(false);
                            }
                        });
            }

            @Override
            public void failure(ClientException ex) {
                logClientException(ex, "unregister endFolder");
                unRegisterListener.onRegister(false);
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
                mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").getChildren().buildRequest().post(sItem, this);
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
                mClient.getDrive().getRoot().getChildren().buildRequest().post(mwItem, this);
            }
        };

        if (mClient == null) {
            new OneDriveClient.Builder()
                    .fromConfig(mOneDriveConfig)
                    .loginAndBuildClient(mApp.get().getActivity(), new ICallback<IOneDriveClient>() {
                        @Override
                        public void success(IOneDriveClient oneDriveClient) {
                            mClient = oneDriveClient;
                            mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
                        }

                        @Override
                        public void failure(ClientException ex) {
                            logClientException(ex, "unregister new client");
                            unRegisterListener.onRegister(false);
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
                                preferences
                                        .edit()
                                        .putString(FIELD_DEVICE_NAME, mDeviceName)
                                        .putBoolean(FIELD_REGISTERED, mRegistered)
                                        .apply();
                                registerListener.onRegister(true);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                logClientException(ex, "doRegister creating folder", new HashMap<String, String>() {{
                                            put("deviceName", deviceName);
                                            put("item.id", item.id);
                                            put("item.name", item.name);
                                            put("item.webUrl", item.webUrl);
                                            put("item.parentReference.id", item.parentReference.id);
                                            put("item.parentReference.path", item.parentReference.path);
                                            put("item.parentReference.driveId", item.parentReference.driveId);
                                            put("item.parentReference.getRawObject().toString()", item.parentReference.getRawObject().toString());
                                            put("item.getRawObject().toString()", item.getRawObject().toString());
                                        }},
                                        ErrorAttachmentLog.attachmentWithText(item.getRawObject().toString(), "item.getRawObject"),
                                        ErrorAttachmentLog.attachmentWithText(item.parentReference.getRawObject().toString(), "item.parentReference.getRawObject"));
                                registerListener.onRegister(false);
                            }
                        });
            }

            @Override
            public void failure(ClientException ex) {
                logClientException(ex, "doRegister endFolder");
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
                mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").getChildren().buildRequest().post(sItem, this);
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
                mClient.getDrive().getRoot().getChildren().buildRequest().post(mwItem, this);
            }
        };

        if (mClient == null) {
            new OneDriveClient.Builder()
                    .fromConfig(mOneDriveConfig)
                    .loginAndBuildClient(mApp.get().getActivity(), new ICallback<IOneDriveClient>() {
                        @Override
                        public void success(IOneDriveClient oneDriveClient) {
                            mClient = oneDriveClient;
                            mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(mwFolder);
                        }

                        @Override
                        public void failure(ClientException ex) {
                            logClientException(ex, "doRegister new client");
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
                } else {
                    registerListener.onRegister(false);
                }
            });
        } else {
            doRegister(deviceName, registerListener);
        }
    }

    private Single<Item> createSubscriberFolder(String subscriber) {
        Log("createSubscriberFolder");
        return Single.create(o -> mClient.getDrive().getRoot().getItemWithPath("MoneyWallet").buildRequest().get(new ICallback<Item>() {
            @Override
            public void success(Item mwItem) {
                Log("createSubscriberFolder -> Single.create -> MoneyWallet -> success");
                mClient.getDrive().getItems(mwItem.id).getItemWithPath("Synchronization").buildRequest().get(new ICallback<Item>() {
                    @Override
                    public void success(Item syncItem) {
                        Log("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> success");
                        mClient.getDrive().getItems(syncItem.id).getChildren(subscriber).buildRequest().get(new ICallback<Item>() {
                            @Override
                            public void success(Item item) {
                                Log("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> success -> get item -> success");
                                o.onSuccess(item);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                Log("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> success -> get item -> failure");
                                if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                                    Log("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> success -> get item -> failure (create item)");
                                    Item newItem = new Item();
                                    newItem.name = subscriber;
                                    newItem.folder = new Folder();
                                    mClient.getDrive().getItems(syncItem.id).getChildren().buildRequest().post(newItem, this);
                                } else {
                                    Log("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> success -> get item -> failure (error)");
                                    logClientException(ex, "createSubscriberFolder Synchronization -> get item");
                                    o.onError(ex);
                                }
                            }
                        });
                    }

                    @Override
                    public void failure(ClientException ex) {
                        Log("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> failure");
                        if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                            Log("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> failure (create sync)");
                            Item newItem = new Item();
                            newItem.name = "Synchronization";
                            newItem.folder = new Folder();
                            mClient.getDrive().getItems(mwItem.id).getChildren().buildRequest().post(newItem, this);
                        } else {
                            Log("createSubscriberFolder -> Single.create -> MoneyWallet -> success -> Synchronization -> failure (error)");
                            logClientException(ex, "createSubscriberFolder Synchronization");
                            o.onError(ex);
                        }
                    }
                });
            }

            @Override
            public void failure(ClientException ex) {
                Log("createSubscriberFolder -> Single.create -> MoneyWallet -> failure");
                if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                    Log("createSubscriberFolder -> Single.create -> MoneyWallet -> failure (create folder)");
                    Item newItem = new Item();
                    newItem.name = "MoneyWallet";
                    newItem.folder = new Folder();
                    mClient.getDrive().getRoot().getChildren().buildRequest().post(newItem, this);
                } else {
                    Log("createSubscriberFolder -> Single.create -> MoneyWallet -> failure (error)");
                    logClientException(ex, "createSubscriberFolder MoneyWallet");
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
                            logClientException(ex, "createBackupFolder MoneyWallet->Backup");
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
                    logClientException(ex, "createBackupFolder MoneyWallet");
                    o.onError(ex);
                }
            }
        }));
    }

    public Completable sendTransaction(String subscriber, String filename, byte[] content) {
        Log("sendTransaction");
        return Completable.create(o -> {
            Log("sendTransaction -> Completable.create");
            String path = String.format("MoneyWallet/Synchronization/%s", subscriber);
            ICallback<Item> folderCallback = new ICallback<Item>() {
                @Override
                public void success(Item item) {
                    Log("sendTransaction -> Completable.create -> folderCallback -> success");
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
                                    logClientException(ex, "sendTransaction content");
                                    o.onError(ex);
                                }
                            });
                }

                @Override
                public void failure(ClientException ex) {
                    Log("sendTransaction -> Completable.create -> folderCallback -> failure");
                    if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                        Log("sendTransaction -> Completable.create -> folderCallback -> failure (create folder)");
                        createSubscriberFolder(subscriber).doOnSuccess(this::success).subscribe();
                    } else {
                        Log("sendTransaction -> Completable.create -> folderCallback -> failure (error)");
                        logClientException(ex, "sendTransaction folderCallback");
                        o.onError(ex);
                    }
                }
            };
            if (mClient == null) {
                Log("sendTransaction -> Completable.create -> new client");
                new OneDriveClient.Builder()
                        .fromConfig(mOneDriveConfig)
                        .loginAndBuildClient(mApp.get().getActivity(), new ICallback<IOneDriveClient>() {
                            @Override
                            public void success(IOneDriveClient oneDriveClient) {
                                Log("sendTransaction -> Completable.create -> new client -> success (get folder)");
                                mClient = oneDriveClient;
                                mClient.getDrive().getRoot().getItemWithPath(path).buildRequest().get(folderCallback);
                            }

                            @Override
                            public void failure(ClientException ex) {
                                Log("sendTransaction -> Completable.create -> new client -> failure");
                                logClientException(ex, "sendTransaction new client");
                                o.onError(ex);
                            }
                        });
            } else {
                Log("sendTransaction -> Completable.create -> client -> get folder");
                mClient.getDrive().getRoot().getItemWithPath(path).buildRequest().get(folderCallback);
            }
        });
    }

    private static class ReadStreamTask extends AsyncTask<Void, Integer, Void> {
        private String mSubscriber;
        private String mItemId;
        private InputStream stream;
        private ObservableEmitter<StringBytes> observable;

        ReadStreamTask(String subscriber, String itemId, InputStream stream, ObservableEmitter<StringBytes> observable) {
            mSubscriber = subscriber;
            mItemId = itemId;
            this.stream = stream;
            this.observable = observable;
        }

        @Override
        protected final Void doInBackground(Void... params) {
            Log("ReadStreamTask (" + mSubscriber + ") : " + mItemId);
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            int nRead;
            byte[] data = new byte[16384];
            try {
                while ((nRead = stream.read(data, 0, data.length)) != -1) {
                    buffer.write(data, 0, nRead);
                }
                buffer.flush();
                Log("ReadStreamTask (" + mSubscriber + ") done");
                observable.onNext(new StringBytes(mItemId, buffer.toByteArray()));
                observable.onComplete();
            } catch (IOException e) {
                Log("ReadStreamTask (" + mSubscriber + ") catch error");
                observable.onError(e);
            }
            return null;
        }
    }

    //    @SuppressWarnings("unchecked")
    public Observable<byte[]> getTransactions(String subscriber) {
        Log("getTransactions (" + subscriber + ")");
        return Observable.<Item>create(o -> {
            Log("getTransactions (" + subscriber + ") -> Observable.create");
            String path = String.format("MoneyWallet/Synchronization/%s", subscriber);
            ICallback<IItemCollectionPage> itemsCallback = new ICallback<IItemCollectionPage>() {
                @Override
                public void success(IItemCollectionPage collection) {
                    Log("getTransactions (" + subscriber + ") -> Observable.create -> itemsCallback -> success");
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
                    Log("getTransactions (" + subscriber + ") -> Observable.create -> itemsCallback -> failure");
                    logClientException(ex, "getTransactions (" + subscriber + ") -> Observable.create -> itemsCallback -> failure");
                    if (ex.isError(OneDriveErrorCodes.ItemNotFound)) {
                        // No folder. Removing this subscriber from the list
                        mRegistered = false;
                        preferences
                                .edit()
                                .putBoolean(FIELD_REGISTERED, mRegistered)
                                .putBoolean(PreferencesHelper.SHARED_DATA_ENABLED, false)
                                .apply();
                        Toast.makeText(mApp.get().getActivity(), "Error while sync. Sync stopped", Toast.LENGTH_LONG).show();
                    }
                    o.onError(ex);
                }
            };
            if (mClient == null) {
                Log("getTransactions (" + subscriber + ") -> Observable.create -> new client");
                new OneDriveClient.Builder()
                        .fromConfig(mOneDriveConfig)
                        .loginAndBuildClient(mApp.get().getActivity(), new ICallback<IOneDriveClient>() {
                            @Override
                            public void success(IOneDriveClient oneDriveClient) {
                                Log("getTransactions (" + subscriber + ") -> Observable.create -> new client -> success (get item)");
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
                                Log("getTransactions (" + subscriber + ") -> Observable.create -> new client -> failure");
                                logClientException(ex, "getTransactions (" + subscriber + ") -> Observable.create -> new client -> failure");
                                o.onError(ex);
                            }
                        });
            } else {
                Log("getTransactions (" + subscriber + ") -> Observable.create -> client (get item)");
                mClient
                        .getDrive()
                        .getRoot()
                        .getItemWithPath(path)
                        .getChildren()
                        .buildRequest()
                        .get(itemsCallback);
            }
        })
                .onErrorReturnItem(new Item())
                .filter(x -> !StringUtils.isEmpty(x.id))
                .subscribeOn(Schedulers.io())
                .observeOn(Schedulers.io())
                .concatMap(itemId -> Observable.<StringStream>create(o -> mClient
                        .getDrive()
                        .getItems(itemId.id)
                        .getContent()
                        .buildRequest()
                        .get(new ICallback<InputStream>() {
                            @Override
                            public void success(InputStream inputStream) {
                                Log("getTransactions (" + subscriber + ") -> Observable.create -> concatMap (get stream) -> success with " + itemId.name);
                                o.onNext(new StringStream(itemId.id, inputStream));
                                o.onComplete();
                            }

                            @Override
                            public void failure(ClientException ex) {
                                Log("getTransactions (" + subscriber + ") -> Observable.create -> concatMap (get stream) -> failure");
                                logClientException(ex, "getTransactions item");
                                o.onError(ex);
                            }
                        })))
                .onErrorReturnItem(new StringStream("", null))
                .filter(x -> !StringUtils.isEmpty(x.string))
                .concatMap(data -> Observable.<StringBytes>create(o -> {
                    String itemId = data.string;
                    InputStream inputStream = data.stream;
                    Log("getTransactions (" + subscriber + ") -> Observable.create -> concatMap (read stream)");
                    new ReadStreamTask(subscriber, itemId, inputStream, o).execute();
//                    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
//                    int nRead;
//                    byte[] data = new byte[16384];
//                    try {
//                        while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
//                            buffer.write(data, 0, nRead);
//                        }
//                        buffer.flush();
//                        Log("getTransactions (" + subscriber + ") -> Observable.create -> concatMap (read stream) done");
//                        o.onNext(new Pair<>(itemId, buffer.toByteArray()));
//                        o.onComplete();
//                    } catch (IOException e) {
//                        Log("getTransactions (" + subscriber + ") -> Observable.create -> concatMap (read stream) -> catch error");
//                        o.onError(e);
//                    }
                }))
                .concatMap(data -> Observable.<byte[]>create(o -> {
                    String itemId = data.string;
                    byte[] bytes = data.bytes;
                    Log("getTransactions (" + subscriber + ") -> Observable.create -> concatMap (delete item)");
                    mClient.getDrive().getItems(itemId).buildRequest().delete(new ICallback<Void>() {
                        @Override
                        public void success(Void aVoid) {
                            Log("getTransactions (" + subscriber + ") -> Observable.create -> concatMap (delete item) -> success");
                            o.onNext(bytes);
                            o.onComplete();
                        }

                        @Override
                        public void failure(ClientException ex) {
                            Log("getTransactions (" + subscriber + ") -> Observable.create -> concatMap (delete item) -> failure");
                            logClientException(ex, "getTransactions delete item");
                            o.onError(ex);
                        }
                    });
                }))
                .subscribeOn(Schedulers.io())
                .observeOn(Schedulers.io());
    }

    static class StringStream {
        String string;
        InputStream stream;

        StringStream(String string, InputStream stream) {
            this.string = string;
            this.stream = stream;
        }
    }

    static class StringBytes {
        String string;
        byte[] bytes;

        StringBytes(String string, byte[] bytes) {
            this.string = string;
            this.bytes = bytes;
        }
    }

    public boolean isNetworkEnabled() {
        if (mApp == null || mApp.get() == null || mApp.get().getActivity() == null)
            return false;

        ConnectivityManager cm = (ConnectivityManager) mApp.get().getActivity().getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            boolean useWiFi = PreferenceManager.getDefaultSharedPreferences(mApp.get().getActivity()).getBoolean("sync_use_wifi_only", false);
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.isConnected() && (!useWiFi || activeNetwork.getType() == ConnectivityManager.TYPE_WIFI);
        }
        return false;
    }

    public Single<Boolean> isInitialized() {
        if (mInitialising)
            return Single.just(false);

        ILogger logger = new DefaultLogger();
        IExecutors executors = new DefaultExecutors(logger);
        mMsaAuthenticator.init(
                executors,
                new DefaultHttpProvider(new DefaultSerializer(logger), new AuthorizationInterceptor(mMsaAuthenticator, logger), executors, logger),
                mApp.get().getActivity(),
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
        }).subscribeOn(Schedulers.io()).observeOn(AndroidSchedulers.mainThread()).map(x -> (Boolean) x);
    }

    public static boolean isSyncEnabled(Context context) {
        if (context != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
            if (preferences != null) {
                return preferences.getBoolean(PreferencesHelper.SHARED_DATA_ENABLED, false);
            }
        }
        return false;
//        return PreferenceManager.getDefaultSharedPreferences(mApp.get().getActivity())
//                .getBoolean(PreferencesHelper.SHARED_DATA_ENABLED, false);
    }

    /**
     * Send database backup file
     *
     * @param content  Bytes to end
     * @param filename Desired filename
     * @return Upload progress 0-100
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
                                    o.onNext((int) (current / (double) max * 100));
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
                        createBackupFolder().doOnSuccess(this::success).subscribe();
                    } else {
                        o.onError(ex);
                    }
                }
            };
            if (mClient == null) {
                new OneDriveClient.Builder()
                        .fromConfig(mOneDriveConfig)
                        .loginAndBuildClient(mApp.get().getActivity(), new ICallback<IOneDriveClient>() {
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

    private void logClientException(ClientException exception, String source) {
        Map<String, String> map = new HashMap<>();
        for (OneDriveErrorCodes code : OneDriveErrorCodes.values()) {
            if (exception.isError(code)) {
                map.put("Code name", code.name());
                map.put("Code string", code.toString());
                map.put("Code int", String.valueOf(code.ordinal()));
                break;
            }
        }
        logClientException(exception, source, map);
    }

    private void logClientException(ClientException exception, String source, Map<String, String> other, ErrorAttachmentLog... attachments) {
        Map<String, String> properties = new HashMap<>(other);
        properties.put("Source", source);
        for (Field field : ClientException.class.getDeclaredFields()) {
            if (field.getName().equals("mErrorCode")) {
                field.setAccessible(true);
                try {
                    Object obj = field.get(exception);
                    if (obj != null)
                        properties.put("ErrorCode", obj.toString());
                } catch (IllegalAccessException ignored) {
                }
                break;
            }
        }
        Crashes.trackError(exception, properties, Arrays.asList(attachments));
    }

    private final MSAAuthenticator mMsaAuthenticator = new MSAAuthenticator() {
        @Override
        public String getClientId() {
            return "000000004C0CA55A";
        }

        @Override
        public String[] getScopes() {
            return new String[]{"offline_access", "onedrive.readwrite"};
        }
    };

    private final IClientConfig mOneDriveConfig = DefaultClientConfig.createWithAuthenticator(mMsaAuthenticator);

}
