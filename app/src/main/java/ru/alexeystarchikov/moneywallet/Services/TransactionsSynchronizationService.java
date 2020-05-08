package ru.alexeystarchikov.moneywallet.Services;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.Keep;
import androidx.preference.PreferenceManager;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.jetbrains.annotations.NotNull;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import javax.inject.Inject;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import io.reactivex.Observable;
import io.reactivex.Single;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;
import io.reactivex.subjects.PublishSubject;
import ru.alexeystarchikov.moneywallet.Cloud.Models.LocationModel;
import ru.alexeystarchikov.moneywallet.Cloud.Models.SplitModel;
import ru.alexeystarchikov.moneywallet.Cloud.Models.TransactionModel;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Cloud.XmlGeneratorFactory;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.AccountDao;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.IntegerUtils;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Tag;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.Services.Notifications.ModelFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationPair;
import ru.alexeystarchikov.moneywallet.Services.Notifications.SyncReceivingNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.SyncSendingNotification;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper;

public class TransactionsSynchronizationService
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    OneDriveClientWrapper mWrapper;
    private App mApp;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();
    private Calendar mCalendarForSend;
    private Calendar mCalendarForReceive;
    private boolean mSending = false;
    private boolean mReceiving = false;
    private PublishSubject<Integer> mSubject = PublishSubject.create();

    public TransactionsSynchronizationService(App app) {
        mApp = app;
        app.getAppComponent().inject(this);
        PreferenceManager.getDefaultSharedPreferences(mApp)
                .registerOnSharedPreferenceChangeListener(this);
        EventBus.getDefault().register(this);

        mCompositeDisposable.add(Single.create(s -> s.onSuccess(0))
                .observeOn(Schedulers.io())
                .delay(1, TimeUnit.MILLISECONDS)
                .subscribe(o -> querySend()));
        mCompositeDisposable.add(Single.create(s -> s.onSuccess(0))
                .observeOn(Schedulers.io())
                .delay(1, TimeUnit.MILLISECONDS)
                .subscribe(o -> queryReceive()));
        mCompositeDisposable.add(mSubject.debounce(1, TimeUnit.SECONDS).subscribe(x -> WidgetHelper.updateAccountsBalanceWidgets(mApp.getActivity())));
    }

    public void destroy() {
        EventBus.getDefault().unregister(this);
        if (mCompositeDisposable != null && !mCompositeDisposable.isDisposed()) {
            mCompositeDisposable.dispose();
        }
    }

    public void restart() {
        mCompositeDisposable.clear();

        mCompositeDisposable.add(Single.create(s -> s.onSuccess(0))
                .observeOn(Schedulers.io())
                .delay(1, TimeUnit.MILLISECONDS)
                .subscribe(o -> querySend()));
        mCompositeDisposable.add(Single.create(s -> s.onSuccess(0))
                .observeOn(Schedulers.io())
                .delay(1, TimeUnit.MILLISECONDS)
                .subscribe(o -> queryReceive()));
        mCompositeDisposable.add(mSubject.debounce(1, TimeUnit.SECONDS).subscribe(x -> WidgetHelper.updateAccountsBalanceWidgets(mApp.getActivity())));
    }

    @Keep
    @Subscribe
    public void onTransactionNotification(TransactionNotificationPair pair) {
        if ((pair.first != null && pair.first.FromSync) || (pair.second != null && pair.second.FromSync))
            return;

        TransactionModel oldTransaction = pair.first != null
                ? TransactionModel.toTransactionModel(pair.first)
                : null;
        TransactionModel newTransaction = pair.second != null
                ? TransactionModel.toTransactionModel(pair.second)
                : null;
        saveToCache(mApp, oldTransaction, newTransaction);
        sendCache();
    }

    private void querySend() {
        if (!OneDriveClientWrapper.isSyncEnabled(mApp))
            return;

        if (mCalendarForSend == null && mWrapper.isRegistered()) {
            sendCache();
        } else {
            Calendar calendar = Calendar.getInstance(Locale.getDefault());
            calendar.add(Calendar.SECOND, -30);
            if (mCalendarForSend != null && calendar.compareTo(mCalendarForSend) > 0 && mWrapper.isRegistered()) {
                sendCache();
            } else {
                Single.create(s -> s.onSuccess(0))
                        .observeOn(Schedulers.io())
                        .delay(30000, TimeUnit.MILLISECONDS)
                        .doOnSuccess(o -> querySend())
                        .subscribe();
                //new Handler().postDelayed(this::querySend, 30000);
            }
        }
    }

    private void queryReceive() {
        if (!OneDriveClientWrapper.isSyncEnabled(mApp))
            return;

        if (mCalendarForReceive == null && mWrapper.isRegistered()) {
            receiveCache();
        } else {
            Calendar calendar = Calendar.getInstance(Locale.getDefault());
            calendar.add(Calendar.SECOND, -30);
            if (mCalendarForReceive != null && calendar.compareTo(mCalendarForReceive) > 0 && mWrapper.isRegistered()) {
                receiveCache();
            } else {
                Single.create(s -> s.onSuccess(0))
                        .observeOn(Schedulers.io())
                        .delay(30000, TimeUnit.MILLISECONDS)
                        .doOnSuccess(o -> queryReceive())
                        .subscribe();
                //new Handler().postDelayed(this::queryReceive, 30000);
            }
        }
    }

    private static List<String> getSubscribers(SharedPreferences sharedPreferences) {
        List<String> list = new ArrayList<>();
        String value = sharedPreferences.getString("sync_subscribers", "");
        Collections.addAll(list, value.split(Pattern.quote(",")));
        int i = 0;
        while (i < list.size()) {
            if (StringUtils.isEmpty(list.get(i)))
                list.remove(i);
            else
                ++i;
        }
        return list;
    }

    static void saveToCache(Context context, TransactionModel oldModel, TransactionModel newModel) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        String sender = preferences.getString("sync_device_name", "");
        for (String subscriber : getSubscribers(preferences)) {
            if (StringUtils.isEmpty(subscriber))
                continue;
            try {
                byte[] bytes = XmlGeneratorFactory.SerializeTransaction(oldModel, newModel, sender, subscriber);
                if (bytes == null)
                    continue;

                String filename = Calendar.getInstance(Locale.getDefault()).getTime().getTime() + "_" + sender + "_" + subscriber + ".xml";
                File folder = new File(context.getFilesDir().getPath() + "/SyncSend");
                if (!folder.exists()) {
                    if (!folder.mkdir())
                        break;
                }
                File file = new File(folder, filename);
                FileOutputStream outputStream = new FileOutputStream(file);
                outputStream.write(bytes);
                outputStream.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void sendCache() {
        if (OneDriveClientWrapper.isSyncEnabled(mApp) && mWrapper.isNetworkEnabled() && !mSending) {
            File folder = new File(mApp.getFilesDir().getPath() + "/SyncSend");
            if (folder.exists() && !mSending) {
                mSending = true;
                File[] files = folder.listFiles();
                if (files != null) {
                    Observable.fromArray(files)
                            .doOnNext(x -> EventBus.getDefault().postSticky(new SyncSendingNotification(true)))
                            .concatMap(file -> {
                                FileInputStream inputStream = new FileInputStream(file);
                                Transformer transformer = TransformerFactory.newInstance().newTransformer();
                                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                                Result output = new StreamResult(byteArrayOutputStream);
                                Source input = new StreamSource(inputStream);
                                try {
                                    transformer.transform(input, output);
                                } catch (TransformerException e) {
                                    Map<String, String> properties = new HashMap<>();
                                    properties.put("Source", "sendCache");
                                    properties.put("File", file.getName());
                                    properties.put("getLocationAsString", e.getLocationAsString());
                                    properties.put("getMessageAndLocation", e.getMessageAndLocation());
                                    if (e.getCause() != null)
                                        properties.put("getCause", e.getCause().toString());

                                    try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(file)))) {
                                        StringBuilder total = new StringBuilder();
                                        for (String line; (line = r.readLine()) != null; ) {
                                            total.append(line).append('\n');
                                        }
                                        properties.put("Input", total.toString());
                                    }

                                    CrashesHelper.logError(e, properties);
                                    return Observable.just(file);
                                }

                                String text = new String(byteArrayOutputStream.toByteArray());
                                String subscriber = text.substring(
                                        text.indexOf("<Dest>") + 6,
                                        text.indexOf("</Dest>")
                                );

                                byte[] bytes = byteArrayOutputStream.toByteArray();
                                inputStream.close();
                                byteArrayOutputStream.close();

                                return Observable.create(
                                        o -> mWrapper.sendTransaction(
                                                subscriber,
                                                file.getName(),
                                                bytes
                                        )
                                                .doOnEvent(x -> {
                                                    o.onNext(file);
                                                    o.onComplete();
                                                })
                                                .doOnError(o::onError)
                                                .subscribe()
                                );
                            })
                            .doOnError(error -> {
                                CrashesHelper.logError(error, "Send transaction");
                                mCalendarForSend = Calendar.getInstance(Locale.getDefault());
                                EventBus.getDefault().postSticky(new SyncSendingNotification(false));
                                mSending = false;
                                querySend();
                            })
                            .doOnNext(file -> {
                                if (!file.delete()) {
                                    throw new IOException("Cannot delete file " + file.getName());
                                }
                            })
                            .doOnComplete(() -> {
                                mCalendarForSend = Calendar.getInstance(Locale.getDefault());
                                EventBus.getDefault().postSticky(new SyncSendingNotification(false));
                                mSending = false;
                                querySend();
                            })
                            .subscribe();
                }
            } else {
                mCalendarForSend = Calendar.getInstance(Locale.getDefault());
                querySend();
            }
        } else {
            mCalendarForSend = Calendar.getInstance(Locale.getDefault());
            querySend();
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (key.equals("sync_enabled")) {
            if (sharedPreferences.getBoolean(key, false)) {
                querySend();
                queryReceive();
            } else {
                File folder = new File(mApp.getFilesDir().getPath() + "/SyncSend");
                if (folder.exists()) {
                    File[] files = folder.listFiles();
                    if (files != null) {
                        for (File file : files) {
                            if (!file.delete()) {
                                Log.d("", file.getName());
                            }
                        }
                    }
                }
            }
        }
    }

    private void receiveCache() {
        if (OneDriveClientWrapper.isSyncEnabled(mApp) && mWrapper.isNetworkEnabled() && !mReceiving) {
            mReceiving = true;
            Log.d(OneDriveClientWrapper.class.getSimpleName(), "Thread " + Thread.currentThread().getName() + ": receiveCache");
            mWrapper.init()
                    .subscribeOn(Schedulers.io())
                    .observeOn(Schedulers.io())
                    .doOnSuccess(initialized -> {
                        String deviceName = PreferenceManager.getDefaultSharedPreferences(mApp).getString("sync_device_name", "");
                        if (!StringUtils.isEmpty(deviceName) && initialized) {
                            File folder = new File(mApp.getFilesDir().getPath() + "/SyncReceive");
                            if (!folder.exists()) {
                                if (!folder.mkdir()) {
                                    mReceiving = false;
                                    mCalendarForReceive = Calendar.getInstance(Locale.getDefault());
                                    queryReceive();
                                    return;
                                }
                            }
                            mWrapper.getTransactions(deviceName)
                                    .subscribeOn(Schedulers.io())
                                    .observeOn(Schedulers.io())
                                    .doOnNext(x -> EventBus.getDefault().postSticky(new SyncReceivingNotification(true)))
                                    .doOnNext(bytes -> receiveTransaction(bytes, new SynchronizationInterface() {
                                        @Override
                                        public void onAddTransaction(TransactionModel model) {
                                            Transaction transaction = TransactionModel.toTransaction(model, mDatabase);
                                            if (transaction == null)
                                                return;
                                            transaction.setId((int) mDatabase.getTransactionDao().add(transaction));
                                            if (model.Position != null) {
                                                TransactionLocation location = LocationModel.toTransactionLocation(model.Position);
                                                location.setTransactionId(transaction.getId());
                                                mDatabase.getTransactionDao().add(location);
                                            }
                                            List<Integer> accountToUpdate = new ArrayList<>();
                                            accountToUpdate.add(transaction.getAccountId());
                                            if (model.OtherTransaction != null) {
                                                Transaction otherTransaction = TransactionModel.toTransaction(model.OtherTransaction, mDatabase);
                                                if (otherTransaction != null) {
                                                    otherTransaction.setOtherTransactionId(transaction.getId());
                                                    otherTransaction.setId((int) mDatabase.getTransactionDao().add(otherTransaction));
                                                    transaction.setOtherTransactionId(otherTransaction.getId());
                                                    mDatabase.getTransactionDao().update(transaction);
                                                    if (model.OtherTransaction.Position != null) {
                                                        TransactionLocation location = LocationModel.toTransactionLocation(model.OtherTransaction.Position);
                                                        location.setTransactionId(otherTransaction.getId());
                                                        mDatabase.getTransactionDao().add(location);
                                                    }
                                                    accountToUpdate.add(otherTransaction.getAccountId());
                                                }
                                            }
                                            if (model.Splits != null && model.Splits.size() > 0) {
                                                for (SplitModel splitModel : model.Splits) {
                                                    Split split = SplitModel.toSplit(splitModel, mDatabase);
                                                    split.setTransactionId(transaction.getId());
                                                    mDatabase.getTransactionDao().add(split);
                                                }
                                            }
                                            if (model.Tags != null) {
                                                //Adding new tags
                                                List<String> allTags = mDatabase.getTagDao().getAllTags();
                                                for (String tag : model.Tags) {
                                                    if (!allTags.contains(tag))
                                                        mDatabase.getTagDao().insert(new Tag(tag));
                                                    mDatabase.getTagDao().addTag(transaction.getId(), tag);
                                                }
                                            }
                                            if (model.OtherTransaction != null && model.OtherTransaction.Tags != null) {
                                                //Adding new tags
                                                List<String> allTags = mDatabase.getTagDao().getAllTags();
                                                for (String tag : model.Tags) {
                                                    if (!allTags.contains(tag))
                                                        mDatabase.getTagDao().insert(new Tag(tag));
                                                    mDatabase.getTagDao().addTag(transaction.getOtherTransactionId(), tag);
                                                }
                                            }

                                            updateAccount(mDatabase.getAccountDao(), accountToUpdate);

                                            TransactionNotification transactionNotification = ModelFactory.toNotification(mDatabase, transaction);
                                            EventBus.getDefault().post(new TransactionNotificationPair(null, transactionNotification, true));
                                            mSubject.onNext(0);
                                        }

                                        @Override
                                        public void onEditTransaction(TransactionModel oldModel, TransactionModel newModel) {
                                            if (mDatabase.getAccountDao().find(oldModel.Account) == null || mDatabase.getAccountDao().find(newModel.Account) == null)
                                                return;
                                            List<Integer> accountToUpdate = new ArrayList<>();
                                            Transaction oldTransaction = mDatabase.getTransactionDao().find(
                                                    oldModel.Date,
                                                    Double.parseDouble(oldModel.Amount),
                                                    oldModel.Account,
                                                    oldModel.Receiver,
                                                    oldModel.Category,
                                                    oldModel.Project
                                            );
                                            TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, oldTransaction);
                                            accountToUpdate.add(oldTransaction.getAccountId());
                                            Date date = DateTypeConverter.toDate(newModel.Date);
                                            if (date != null)
                                                oldTransaction.setDate(date);
                                            oldTransaction.setAccountId(mDatabase.getAccountDao().find(newModel.Account).getId());
                                            if (!StringUtils.isEmpty(newModel.Receiver)) {
                                                Receiver receiver = mDatabase.getReceiverDao().find(newModel.Receiver);
                                                if (receiver == null) {
                                                    receiver = new Receiver();
                                                    receiver.setName(newModel.Receiver);
                                                    receiver.setId((int) mDatabase.getReceiverDao().add(receiver));
                                                }
                                                oldTransaction.setReceiverId(receiver.getId());
                                            } else {
                                                oldTransaction.setReceiverId(null);
                                            }
                                            oldTransaction.setAmount(BigDecimal.valueOf(Double.parseDouble(newModel.Amount)));
                                            accountToUpdate.add(oldTransaction.getAccountId());
                                            oldTransaction.setMemo(newModel.Memo);
                                            oldTransaction.setNumber(newModel.Number);
                                            oldTransaction.setConfirmed(newModel.IsConfirmed);
                                            oldTransaction.setContact(newModel.Contact);
                                            if (!StringUtils.isEmpty(newModel.Project)) {
                                                Project project;
                                                String[] parts = newModel.Project.split(":");
                                                project = mDatabase.getProjectDao().findFullname(newModel.Project);
                                                if (project == null) {
                                                    if (parts.length == 1) {
                                                        project = new Project(parts[0], null);
                                                        project.setId((int) mDatabase.getProjectDao().add(project));
                                                    } else {
                                                        Integer parentId = null;
                                                        for (int i = 0; i < parts.length; ++i) {
                                                            project = parentId != null ? mDatabase.getProjectDao().find(parts[i], parentId) : mDatabase.getProjectDao().find(parts[i]);
                                                            if (project == null) {
                                                                project = new Project(parts[i], null);
                                                                project.setParentId(parentId);
                                                                String[] fullNameParts = Arrays.copyOfRange(parts, 0, i + 1);
                                                                project.setFullName(TextUtils.join(":", fullNameParts));
                                                                parentId = (int) mDatabase.getProjectDao().add(project);
                                                            } else {
                                                                parentId = project.getId();
                                                            }
                                                        }
                                                    }
                                                }
                                                if (project != null)
                                                    oldTransaction.setProjectId(project.getId());
                                            } else {
                                                oldTransaction.setProjectId(null);
                                            }
                                            if (!StringUtils.isEmpty(newModel.Category)) {
                                                String[] parts = newModel.Category.split(":");
                                                Integer parentId = null;
                                                Category category;
                                                for (int i = 0; i < parts.length; ++i) {
                                                    category = parentId != null ? mDatabase.getCategoryDao().find(parts[i], parentId) : mDatabase.getCategoryDao().find(parts[i]);
                                                    if (category == null) {
                                                        category = new Category(parts[i], oldTransaction.getAmount().compareTo(BigDecimal.ZERO) > 0);
                                                        category.setParentId(parentId);
                                                        StringBuilder name = new StringBuilder(parts[0]);
                                                        for (int j = 1; j < i; ++j) {
                                                            name.append(":").append(parts[j]);
                                                        }
                                                        if (i > 0) {
                                                            name.append(":").append(parts[i]);
                                                        }
                                                        category.setFullName(name.toString());
                                                        parentId = (int) mDatabase.getCategoryDao().add(category);
                                                    } else {
                                                        parentId = category.getId();
                                                    }
                                                }
                                                oldTransaction.setCategoryId(parentId);
                                            } else {
                                                oldTransaction.setCategoryId(null);
                                            }
                                            if (newModel.OtherTransaction != null) {
                                                //process transfer
                                                Transaction otherTransaction = TransactionModel.toTransaction(newModel.OtherTransaction, mDatabase);
                                                if (otherTransaction != null) {
                                                    accountToUpdate.add(otherTransaction.getAccountId());
                                                    if (oldModel.OtherTransaction == null) {
                                                        //Create transfer
                                                        mDatabase.getTransactionDao().removeSplits(oldTransaction.getId());
                                                        otherTransaction.setOtherTransactionId(oldTransaction.getId());
                                                        int id = (int) mDatabase.getTransactionDao().add(otherTransaction);
                                                        otherTransaction.setId(id);
                                                        oldTransaction.setOtherTransactionId(id);
                                                    } else {
                                                        Transaction oldOtherTransaction = findTransaction(mDatabase, oldModel.OtherTransaction);
                                                        accountToUpdate.add(oldOtherTransaction.getAccountId());
                                                        otherTransaction.setId(oldOtherTransaction.getId());
                                                        otherTransaction.setOtherTransactionId(oldOtherTransaction.getOtherTransactionId());
                                                        mDatabase.getTransactionDao().update(otherTransaction);
                                                    }
                                                }
                                            } else if (oldModel.OtherTransaction != null && oldTransaction.getOtherTransactionId() != null) {
                                                //Have to remove paired transaction from transfer
                                                Transaction oldOtherTransaction = mDatabase.getTransactionDao().get(oldTransaction.getOtherTransactionId());
                                                accountToUpdate.add(oldOtherTransaction.getAccountId());
                                                mDatabase.getTransactionDao().removeLocation(oldTransaction.getOtherTransactionId());
                                                mDatabase.getTransactionDao().removeSplits(oldTransaction.getOtherTransactionId());
                                                mDatabase.getTransactionDao().removeTransaction(oldTransaction.getOtherTransactionId());
                                                oldTransaction.setOtherTransactionId(null);
                                            }
                                            mDatabase.getTransactionDao().update(oldTransaction);
                                            //Splits
                                            if (oldModel.Splits != null || newModel.Splits != null) {
                                                boolean syncStateConsistency = true;
                                                List<Split> resolvedSplits = new ArrayList<>();
                                                List<Split> presentSplits = mDatabase.getTransactionDao().getSplits(oldTransaction.getId());
                                                List<Split> oldSplits = new ArrayList<>();
                                                if (oldModel.Splits != null) {
                                                    for (SplitModel splitModel : oldModel.Splits) {
                                                        oldSplits.add(SplitModel.toSplit(splitModel, mDatabase));
                                                    }
                                                    //Splits in DB should 100% match to "old sync model"
                                                    for (Split syncSplit : oldSplits) {
                                                        for (Split dbSplit : presentSplits) {
                                                            if (syncSplit.getAmount().compareTo(dbSplit.getAmount()) == 0 &&
                                                                    !IntegerUtils.valueChanged(syncSplit.getCategoryId(), dbSplit.getCategoryId()) &&
                                                                    !IntegerUtils.valueChanged(syncSplit.getProjectId(), dbSplit.getProjectId()) &&
                                                                    !StringUtils.textChanged(syncSplit.getMemo(), dbSplit.getMemo())) {
                                                                resolvedSplits.add(syncSplit);
                                                                break;
                                                            }
                                                        }
                                                    }
                                                    if (resolvedSplits.size() != presentSplits.size()) {
                                                        //Current DB state is not matching to old sync state
                                                        //Removing all current splits
                                                        mDatabase.getTransactionDao().removeSplits(oldTransaction.getId());
                                                        syncStateConsistency = false;
                                                    }
                                                }
                                                List<Split> newSplits = new ArrayList<>();
                                                if (newModel.Splits != null) {
                                                    for (SplitModel splitModel : newModel.Splits) {
                                                        newSplits.add(SplitModel.toSplit(splitModel, mDatabase));
                                                    }
                                                    if (resolvedSplits.size() != presentSplits.size()) {
                                                        //Current DB state is not matching to old sync state
                                                        //Adding new splits
                                                        for (Split split : newSplits) {
                                                            split.setTransactionId(oldTransaction.getId());
                                                            split.setId(0);
                                                            mDatabase.getTransactionDao().add(split);
                                                        }
                                                        syncStateConsistency = false;
                                                    }
                                                }
                                                if (syncStateConsistency) {
                                                    //Current DB state is matching to old sync state
                                                    int i = 0;
                                                    //Removed/Edited splits
                                                    while (i < oldSplits.size()) {
                                                        Split split = null;
                                                        for (int j = 0; j < newSplits.size(); ++j) {
                                                            if (newSplits.get(j).getId() == oldSplits.get(i).getId()) {
                                                                split = newSplits.get(j);
                                                                break;
                                                            }
                                                        }
                                                        Split currentSplit = null;
                                                        for (int j = 0; j < presentSplits.size(); ++j) {
                                                            Split ps = presentSplits.get(j);

                                                            if (ps.getAmount().compareTo(oldSplits.get(i).getAmount()) == 0 &&
                                                                    !IntegerUtils.valueChanged(ps.getCategoryId(), oldSplits.get(i).getCategoryId()) &&
                                                                    !IntegerUtils.valueChanged(ps.getProjectId(), oldSplits.get(i).getProjectId()) &&
                                                                    !StringUtils.textChanged(ps.getMemo(), oldSplits.get(i).getMemo())) {
                                                                currentSplit = ps;
                                                                break;
                                                            }
                                                        }
                                                        if (split == null) {
                                                            //Removed split
                                                            if (currentSplit != null) {
                                                                mDatabase.getTransactionDao().remove(currentSplit);
                                                                presentSplits.remove(currentSplit);
                                                                oldSplits.remove(i);
                                                            } else {
                                                                ++i;
                                                            }
                                                        } else if (currentSplit != null) {
                                                            //Edited split
                                                            currentSplit.setAmount(split.getAmount());
                                                            currentSplit.setCategoryId(split.getCategoryId());
                                                            currentSplit.setProjectId(split.getProjectId());
                                                            currentSplit.setMemo(split.getMemo());
                                                            mDatabase.getTransactionDao().update(currentSplit);
                                                            oldSplits.remove(i);
                                                            for (int j = 0; j < newSplits.size(); ++j) {
                                                                if (newSplits.get(j).getId() == split.getId()) {
                                                                    //When editing splits old and new sync id are the same
                                                                    newSplits.remove(j);
                                                                    break;
                                                                }
                                                            }
                                                        } else {
                                                            ++i;
                                                        }
                                                    }
                                                    //All rest items are new splits
                                                    //Added new splits
                                                    for (Split split : newSplits) {
                                                        split.setTransactionId(oldTransaction.getId());
                                                        split.setId(0);
                                                        mDatabase.getTransactionDao().add(split);
                                                    }
                                                }
                                            }
                                            //Location
                                            TransactionLocation oldLocation = mDatabase.getTransactionDao().getLocation(oldTransaction.getId());
                                            TransactionLocation newLocation = null;
                                            if (newModel.Position != null) {
                                                newLocation = LocationModel.toTransactionLocation(newModel.Position);
                                            }
                                            if (oldLocation != null) {
                                                if (newLocation == null) {
                                                    mDatabase.getTransactionDao().remove(oldLocation);
                                                } else {
                                                    oldLocation.assignData(newLocation);
                                                    mDatabase.getTransactionDao().update(oldLocation);
                                                }
                                            } else if (newLocation != null) {
                                                newLocation.setTransactionId(oldTransaction.getId());
                                                mDatabase.getTransactionDao().add(newLocation);
                                            }

                                            //Tags
                                            List<String> currentTags = mDatabase.getTagDao().getTags(oldTransaction.getId());
                                            //Removing tags
                                            for (String tag : currentTags) {
                                                if (newModel.Tags == null || !newModel.Tags.contains(tag)) {
                                                    mDatabase.getTagDao().removeTag(oldTransaction.getId(), tag);
                                                    if (mDatabase.getTagDao().tagIsNotUsing(tag)) {
                                                        mDatabase.getTagDao().removeTag(tag);
                                                    }
                                                }
                                            }
                                            //Adding new tags
                                            if (newModel.Tags != null) {
                                                List<String> allTags = mDatabase.getTagDao().getAllTags();
                                                for (String tag : newModel.Tags) {
                                                    if (!currentTags.contains(tag)) {
                                                        if (!allTags.contains(tag))
                                                            mDatabase.getTagDao().insert(new Tag(tag));
                                                        mDatabase.getTagDao().addTag(oldTransaction.getId(), tag);
                                                    }
                                                }
                                            }
                                            if (newModel.OtherTransaction != null && oldTransaction.getOtherTransactionId() != null) {
                                                //Tags
                                                currentTags = mDatabase.getTagDao().getTags(oldTransaction.getOtherTransactionId());
                                                //Removing tags
                                                for (String tag : currentTags) {
                                                    if (newModel.OtherTransaction.Tags == null || !newModel.OtherTransaction.Tags.contains(tag)) {
                                                        mDatabase.getTagDao().removeTag(oldTransaction.getOtherTransactionId(), tag);
                                                    }
                                                    if (mDatabase.getTagDao().tagIsNotUsing(tag)) {
                                                        mDatabase.getTagDao().removeTag(tag);
                                                    }
                                                }
                                                //Adding new tags
                                                if (newModel.OtherTransaction.Tags != null) {
                                                    List<String> allTags = mDatabase.getTagDao().getAllTags();
                                                    for (String tag : newModel.OtherTransaction.Tags) {
                                                        if (!currentTags.contains(tag)) {
                                                            if (!allTags.contains(tag))
                                                                mDatabase.getTagDao().insert(new Tag(tag));
                                                            mDatabase.getTagDao().addTag(oldTransaction.getOtherTransactionId(), tag);
                                                        }
                                                    }
                                                }
                                            }

                                            updateAccount(mDatabase.getAccountDao(), accountToUpdate);

                                            TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, oldTransaction);
                                            EventBus.getDefault().post(new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification, true));
                                            mSubject.onNext(0);
                                        }

                                        @Override
                                        public void onRemoveTransaction(TransactionModel model) {
                                            if (mDatabase.getAccountDao().find(model.Account) == null)
                                                return;
                                            if (model.OtherTransaction != null &&
                                                    mDatabase.getAccountDao().find(model.OtherTransaction.Account) == null)
                                                return;
                                            Transaction transaction = mDatabase.getTransactionDao().find(
                                                    model.Date,
                                                    Double.parseDouble(model.Amount),
                                                    model.Account,
                                                    model.Receiver,
                                                    model.Category,
                                                    model.Project
                                            );
                                            List<Integer> accountToUpdate = new ArrayList<>();
                                            TransactionNotification transactionNotification = ModelFactory.toNotification(mDatabase, transaction);
                                            if (transaction != null) {
                                                accountToUpdate.add(transaction.getAccountId());
                                            }
                                            if (model.OtherTransaction != null) {
                                                transaction = mDatabase.getTransactionDao().find(
                                                        model.OtherTransaction.Date,
                                                        Double.parseDouble(model.OtherTransaction.Amount),
                                                        model.OtherTransaction.Account,
                                                        model.OtherTransaction.Receiver,
                                                        model.OtherTransaction.Category,
                                                        model.OtherTransaction.Project
                                                );
                                                if (transaction != null) {
                                                    accountToUpdate.add(transaction.getAccountId());
                                                }
                                            }

                                            updateAccount(mDatabase.getAccountDao(), accountToUpdate);

                                            if (transaction != null) {
                                                mDatabase.getTransactionDao().removeTransaction(transaction);
                                            }
                                            EventBus.getDefault().post(new TransactionNotificationPair(transactionNotification, null, true));
                                            mSubject.onNext(0);
                                        }
                                    }))
                                    .doOnError(exception -> {
                                        mCalendarForReceive = Calendar.getInstance(Locale.getDefault());
                                        EventBus.getDefault().postSticky(new SyncReceivingNotification(false));
                                        mReceiving = false;
                                        queryReceive();
                                    })
                                    .doOnComplete(() -> {
                                        mCalendarForReceive = Calendar.getInstance(Locale.getDefault());
                                        EventBus.getDefault().postSticky(new SyncReceivingNotification(false));
                                        mReceiving = false;
                                        queryReceive();
                                    })
                                    .subscribe();
                        } else {
                            mCalendarForReceive = Calendar.getInstance(Locale.getDefault());
                            mReceiving = false;
                            queryReceive();
                        }
                    })
                    .doOnError(exception -> {
                        mCalendarForReceive = Calendar.getInstance(Locale.getDefault());
                        mReceiving = false;
                        queryReceive();
                    })
                    .subscribe();
        } else {
            mCalendarForReceive = Calendar.getInstance(Locale.getDefault());
            queryReceive();
        }
    }

    //TODO: Save items in receive and then process them
//    private void saveItem(byte[] bytes, File folder) {
//        long time = Calendar.getInstance(Locale.getDefault()).getTime().getTime();
//        File file = new File(folder, time + ".xml");
//        try {
//            if (file.createNewFile()) {
//                FileOutputStream stream = new FileOutputStream(file);
//                stream.write(bytes);
//                stream.flush();
//                stream.close();
//            }
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
//    }

    public interface SynchronizationInterface {
        void onAddTransaction(TransactionModel model);

        void onEditTransaction(TransactionModel oldModel, TransactionModel newModel);

        void onRemoveTransaction(TransactionModel model);
    }

    private void receiveTransaction(@NotNull byte[] data, @NotNull SynchronizationInterface sync) {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try {
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document dom = builder.parse(new ByteArrayInputStream(data));
            Element root = dom.getDocumentElement();
            String operation = "";
            String sender = "";
            String dest = "";
            Node sourceTransactionNode = null;
            NodeList nodes = root.getChildNodes();
            for (int i = 0; i < nodes.getLength(); ++i) {
                Node node = nodes.item(i);
                switch (node.getNodeName()) {
                    case "Operation":
                        operation = node.getTextContent();
                        break;
                    case "Sender":
                        sender = node.getTextContent();
                        break;
                    case "Dest":
                        dest = node.getTextContent();
                        break;
                    case "SourceTransaction":
                        sourceTransactionNode = node;
                        break;
                }
            }
            SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(mApp);
            if (dest.equals(sharedPreferences.getString("sync_device_name", "")) && getSubscribers(sharedPreferences).contains(sender)) {
                TransactionModel newModel = parseModel(root);
                switch (operation) {
                    case "Add":
                        sync.onAddTransaction(newModel);
                        break;
                    case "Edit":
                        TransactionModel oldModel = parseModel(sourceTransactionNode);
                        sync.onEditTransaction(oldModel, newModel);
                        break;
                    case "Delete":
                        sync.onRemoveTransaction(newModel);
                        break;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private TransactionModel parseModel(Node elementNode) {
        TransactionModel model = new TransactionModel();
        parseModelBody(model, elementNode);
        NodeList nodes = elementNode.getChildNodes();
        for (int i = 0; i < nodes.getLength(); ++i) {
            if (nodes.item(i).getNodeName().equals("OtherTransaction")) {
                model.OtherTransaction = new TransactionModel();
                parseModelBody(model.OtherTransaction, nodes.item(i));
            }
        }
        return model;
    }

    private void parseModelBody(TransactionModel model, Node elementNode) {
        NodeList nodes = elementNode.getChildNodes();
        for (int i = 0; i < nodes.getLength(); ++i) {
            Node node = nodes.item(i);
            switch (node.getNodeName()) {
                case "ID":
                    model.ID = node.getTextContent();
                    break;
                case "Account":
                    model.Account = node.getTextContent();
                    break;
                case "Date":
                    model.Date = node.getTextContent();
                    break;
                case "Receiver":
                    model.Receiver = node.getTextContent();
                    break;
                case "Amount":
                    model.Amount = node.getTextContent();
                    break;
                case "Category":
                    model.Category = node.getTextContent();
                    break;
                case "Project":
                    model.Project = node.getTextContent();
                    break;
                case "Memo":
                    model.Memo = node.getTextContent();
                    break;
                case "Number":
                    model.Number = node.getTextContent();
                    break;
                case "IsConfirmed":
                    model.IsConfirmed = node.getTextContent().equals("true");
                    break;
                case "Contact":
                    model.Contact = node.getTextContent();
                    break;
                case "Splits":
                    NodeList splitNodes = node.getChildNodes();
                    model.Splits = new ArrayList<>();
                    for (int j = 0; j < splitNodes.getLength(); ++j) {
                        if (splitNodes.item(j).getNodeName().equals("Split")) {
                            model.Splits.add(parseSplitModel(splitNodes.item(j)));
                        }
                    }
                    break;
                case "Tags":
                    model.Tags = parseTags(node);
                    break;
                case "Position":
                    model.Position = parseLocationModel(node);
                    break;
            }
        }
    }

    private SplitModel parseSplitModel(@NotNull Node elementNode) {
        SplitModel model = new SplitModel();
        NodeList nodes = elementNode.getChildNodes();
        for (int i = 0; i < nodes.getLength(); ++i) {
            Node node = nodes.item(i);
            switch (node.getNodeName()) {
                case "ID":
                    model.ID = node.getTextContent();
                    break;
                case "Amount":
                    model.Amount = node.getTextContent();
                    break;
                case "Category":
                    model.Category = node.getTextContent();
                    break;
                case "Project":
                    model.Project = node.getTextContent();
                    break;
                case "Memo":
                    model.Memo = node.getTextContent();
                    break;
            }
        }
        return model;
    }

    private static LocationModel parseLocationModel(@NotNull Node elementNode) {
        LocationModel model = new LocationModel();
        NodeList nodes = elementNode.getChildNodes();
        for (int i = 0; i < nodes.getLength(); ++i) {
            Node node = nodes.item(i);
            switch (node.getNodeName()) {
                case "ID":
                    model.ID = node.getTextContent();
                    break;
                case "Latitude":
                    model.Latitude = node.getTextContent();
                    break;
                case "Longitude":
                    model.Longitude = node.getTextContent();
                    break;
                case "Accuracy":
                    model.Accuracy = node.getTextContent();
                    break;
                case "Altitude":
                    model.Altitude = node.getTextContent();
                    break;
                case "AltitudeAccuracy":
                    model.AltitudeAccuracy = node.getTextContent();
                    break;
                case "Source":
                    model.Source = node.getTextContent();
                    break;
            }
        }
        return model;
    }

    private static List<String> parseTags(@NotNull Node elementNode) {
        if (!elementNode.hasChildNodes())
            return null;
        List<String> tags = new ArrayList<>();
        NodeList nodes = elementNode.getChildNodes();
        for (int i = 0; i < nodes.getLength(); ++i) {
            Node node = nodes.item(i);
            if (node.getNodeName().equals("string"))
                tags.add(node.getTextContent());
        }
        return tags;
    }

    private void updateAccount(AccountDao dao, List<Integer> accountIds) {
        for (int id : accountIds) {
            Account account = dao.get(id);
            account.setBalance(
                    BigDecimal.valueOf(dao.getBalance(id))
            );
            dao.update(account);
        }
    }

    private Transaction findTransaction(MoneyWalletDatabase db, TransactionModel model) {
        return db.getTransactionDao().find(
                model.Date,
                Double.parseDouble(model.Amount),
                model.Account,
                model.Receiver,
                model.Category,
                model.Project
        );
    }

}
