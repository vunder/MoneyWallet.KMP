package ru.alexeystarchikov.moneywallet.Accounts;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.NonNull;

import android.os.Parcelable;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.exifinterface.media.ExifInterface;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.ViewModels.AccountEditViewModel;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class AccountEditFragment extends Fragment {

    private static final String ARG_ACCOUNT_ID = "ACCOUNT_ID";

    public static AccountEditFragment newInstance(int accountId) {
        AccountEditFragment fragment = new AccountEditFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_ACCOUNT_ID, accountId);
        fragment.setArguments(args);
        return fragment;
    }

    private int mAccountId;
    private Account mAccount;
    private Currency mCurrency;
    private BigDecimal mInitialBalance = BigDecimal.ZERO;
    private CompositeDisposable mDisposable = new CompositeDisposable();
    private AccountEditViewModel viewModel;
    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    ViewModelProvider.Factory mViewModelFactory;

    public AccountEditFragment() {
        // Required empty public constructor
    }

    private static final String FIELD_TYPE = "TYPE";
    private static final String FIELD_NAME = "NAME";
    private static final String FIELD_CURRENCY_ID = "CURRENCY_ID";
    private static final String FIELD_INITIAL_BALANCE = "INITIAL_BALANCE";
    private static final String FIELD_CONSIDER = "CONSIDER";
    private static final String FIELD_IS_OPEN = "IS_OPEN";
    private static final String FIELD_DESCRIPTION = "DESCRIPTION";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setHasOptionsMenu(true);
        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
        viewModel = new ViewModelProvider(this, mViewModelFactory).get(AccountEditViewModel.class);

        if (getArguments() != null) {
            mAccountId = getArguments().getInt(ARG_ACCOUNT_ID);
        }
        viewModel.init(getContext(), mAccountId);

        if (getActivity() != null) {
            if (mAccountId > 0) {
                getActivity().setTitle(R.string.account_edit_title);
            } else {
                getActivity().setTitle(R.string.account_create_title);
            }
        }

        if (getContext() != null) {
            if (mAccountId > 0) {
                mCurrency = mDatabase.getCurrencyDao().getForAccount(mAccountId);
                mAccount = mDatabase.getAccountDao().get(mAccountId);
            } else {
                mCurrency = mDatabase.getCurrencyDao().getMainCurrency();
                if (mCurrency == null) {
                    List<Currency> currencies = mDatabase.getCurrencyDao().getAll();
                    if (!currencies.isEmpty()) {
                        mCurrency = currencies.get(0);
                    }
                }
                if (mCurrency == null) {
                    //No currencies, creating new one
                    mDatabase.getCurrencyDao().add(new Currency("US Dollar", "$", 2, "USD", true, true));
                    mCurrency = mDatabase.getCurrencyDao().getMainCurrency();
                }
                mAccount = new Account("", AccountType.Cash, mCurrency);
            }
            boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
            mCurrency.setPreserveDecimals(preserveDecimals);

            if (savedInstanceState != null) {
                if (savedInstanceState.containsKey(FIELD_TYPE)) {
                    mAccount.setType(AccountType.fromInt(savedInstanceState.getInt(FIELD_TYPE)));
                }
                if (savedInstanceState.containsKey(FIELD_NAME)) {
                    String value = savedInstanceState.getString(FIELD_NAME);
                    if (value != null) {
                        mAccount.setName(value);
                    }
                }
                if (savedInstanceState.containsKey(FIELD_CURRENCY_ID)) {
                    mCurrency = mDatabase.getCurrencyDao().get(savedInstanceState.getInt(FIELD_CURRENCY_ID));
                    mAccount.setCurrencyId(mCurrency.getId());
                }
                if (savedInstanceState.containsKey(FIELD_INITIAL_BALANCE)) {
                    mInitialBalance = (BigDecimal) savedInstanceState.getSerializable(FIELD_INITIAL_BALANCE);
                }
                if (savedInstanceState.containsKey(FIELD_IS_OPEN)) {
                    mAccount.setOpen(savedInstanceState.getBoolean(FIELD_IS_OPEN));
                }
                if (savedInstanceState.containsKey(FIELD_CONSIDER)) {
                    mAccount.setConsiderBalance(savedInstanceState.getBoolean(FIELD_CONSIDER));
                }
                if (savedInstanceState.containsKey(FIELD_DESCRIPTION)) {
                    mAccount.setDescription(savedInstanceState.getString(FIELD_DESCRIPTION));
                }
            }
        }
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();

        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mDisposable.dispose();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putInt(FIELD_TYPE, mAccount.getType().ordinal());
        outState.putString(FIELD_NAME, mAccount.getName());
        outState.putInt(FIELD_CURRENCY_ID, mAccount.getCurrencyId());
        outState.putSerializable(FIELD_INITIAL_BALANCE, mInitialBalance);
        outState.putBoolean(FIELD_IS_OPEN, mAccount.isOpen());
        outState.putBoolean(FIELD_CONSIDER, mAccount.isConsiderBalance());
        outState.putString(FIELD_DESCRIPTION, mAccount.getDescription());
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account_edit, container, false);
        unbinder = ButterKnife.bind(this, view);

        RxTextView.textChanges(nameInputEditText).distinctUntilChanged().doOnNext(viewModel::setName).subscribe();
        RxTextView.textChanges(descriptionEditText).distinctUntilChanged().doOnNext(viewModel::setDescription).subscribe();

        bindView(view);

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        viewModel.editMode().observe(getViewLifecycleOwner(), editMode -> {
            mAmountButton.setVisibility(editMode ? View.GONE : View.VISIBLE);
            amountTitleTextView.setVisibility(editMode ? View.GONE : View.VISIBLE);
            accountTypeSpinner.setVisibility(editMode ? View.GONE : View.VISIBLE);
            accountTypeTitleTextView.setVisibility(editMode ? View.GONE : View.VISIBLE);
        });
        viewModel.name().observe(getViewLifecycleOwner(), text -> {
            String oldText = nameInputEditText.getText() != null ? nameInputEditText.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                nameInputEditText.setText(text);
                if (!StringUtils.isEmpty(text)) {
                    nameInputLayout.setError(null);
                }
            }
        });
        viewModel.initialBalanceText().observe(getViewLifecycleOwner(), mAmountButton::setText);
        viewModel.opened().observe(getViewLifecycleOwner(), openedSwitch::setChecked);
        viewModel.considered().observe(getViewLifecycleOwner(), considerSwitch::setChecked);
        viewModel.description().observe(getViewLifecycleOwner(), text -> {
            String oldText = descriptionEditText.getText() != null ? descriptionEditText.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                descriptionEditText.setText(text);
            }
        });
    }

    private void addIntentsToList(Context context, List<Intent> list, Intent intent) {
        List<ResolveInfo> resInfo = context.getPackageManager().queryIntentActivities(intent, 0);
        for (ResolveInfo resolveInfo : resInfo) {
            String packageName = resolveInfo.activityInfo.packageName;
            Intent targetedIntent = new Intent(intent);
            targetedIntent.setPackage(packageName);
            list.add(targetedIntent);
        }
    }

    private static final int PERMISSIONS_REQUEST = 1;
    private static final int IMAGE_REQUEST = 2;

    @BindView(R.id.account_edit_name_layout)
    TextInputLayout nameInputLayout;
    @BindView(R.id.account_edit_name)
    TextInputEditText nameInputEditText;
    @BindView(R.id.account_edit_type_title)
    Spinner accountTypeTitleTextView;
    @BindView(R.id.account_edit_type)
    Spinner accountTypeSpinner;
    @BindView(R.id.account_edit_initial_balance_title)
    TextView amountTitleTextView;
    @BindView(R.id.account_edit_initial_balance)
    Button mAmountButton;
    @BindView(R.id.account_edit_description)
    TextInputEditText descriptionEditText;
    @BindView(R.id.image)
    ImageView mImageView;
    @BindView(R.id.clear_image_button)
    ImageButton mClearImageButton;
    @BindView(R.id.account_edit_status)
    Switch openedSwitch;
    @BindView(R.id.account_edit_consider)
    Switch considerSwitch;

    private Unbinder unbinder;

    @OnClick(R.id.image)
    void selectImage() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }

        boolean hasCamera = ActivityCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        boolean hasStorage = ActivityCompat.checkSelfPermission(activity, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        if (!hasCamera && !hasStorage) {
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA);
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_EXTERNAL_STORAGE);
            ActivityCompat.requestPermissions(activity, new String[]{Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE}, PERMISSIONS_REQUEST);
        } else {
            doSelectImage();
        }
    }

    @OnClick(R.id.clear_image_button)
    void clearImage() {
        mAccount.setImage(null);
        updateAccountDefaultImage();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == PERMISSIONS_REQUEST) {
            boolean granted = false;
            for (int res : grantResults) {
                granted = granted || res == PackageManager.PERMISSION_GRANTED;
            }
            if (grantResults.length > 0 && granted) {
                doSelectImage();
            }
        } else {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == IMAGE_REQUEST && resultCode == Activity.RESULT_OK) {
            Bundle extras = data.getExtras();
            if (extras != null && extras.containsKey("data")) {
                Bitmap selectedImage = (Bitmap) data.getExtras().get("data");
                if (selectedImage != null) {
                    setAccountBitmap(selectedImage, 0);
                }
            } else if (getContext() != null) {
                Uri uri = data.getData();
                if (uri != null) {
                    Bitmap bitmap = null;
                    int rotation = 0;
                    try {
                        InputStream inputStream = getContext().getContentResolver().openInputStream(uri);
                        if (inputStream != null) {
                            bitmap = BitmapFactory.decodeStream(inputStream);
                            inputStream.close();
                        }
                        inputStream = getContext().getContentResolver().openInputStream(uri);
                        if (inputStream != null) {
                            ExifInterface exif = new ExifInterface(inputStream);
                            int exifRotation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                            rotation = exifToDegrees(exifRotation);
                            inputStream.close();
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                        rotation = 0;
                    }
                    if (bitmap != null) {
                        setAccountBitmap(bitmap, rotation);
                    }
                }
            }
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @OnCheckedChanged(R.id.account_edit_status)
    void accountOpenedCheckedChanged(boolean flag) {
        viewModel.setOpened(flag);
    }

    @OnCheckedChanged(R.id.account_edit_consider)
    void accountConsideredCheckedChanged(boolean flag) {
        viewModel.setConsidered(flag);
    }

    @OnClick(R.id.account_edit_initial_balance)
    void initialBalanceClick() {
        AmountDialogFragment dialog = AmountDialogFragment.newInstance(viewModel.getInitialBalance(), viewModel.getCurrency(), false);
        dialog.setAmountDialogListener(viewModel::setInitialBalance);
        if (getActivity() != null) {
            dialog.show(getActivity().getSupportFragmentManager(), "InitialBalanceEditDialog");
        }
    }

    private int exifToDegrees(int exifOrientation) {
        if (exifOrientation == ExifInterface.ORIENTATION_ROTATE_90) {
            return 90;
        } else if (exifOrientation == ExifInterface.ORIENTATION_ROTATE_180) {
            return 180;
        } else if (exifOrientation == ExifInterface.ORIENTATION_ROTATE_270) {
            return 270;
        }
        return 0;
    }

    private void doSelectImage() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }

        boolean hasCamera = ActivityCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        boolean hasStorage = ActivityCompat.checkSelfPermission(activity, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;

        List<Intent> intentList = new ArrayList<>();

        Intent pickIntent = new Intent(Intent.ACTION_PICK,
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        Intent takePhotoIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

        if (hasStorage && hasCamera) {
            addIntentsToList(activity, intentList, pickIntent);
            addIntentsToList(activity, intentList, takePhotoIntent);

            Intent chooserIntent = Intent.createChooser(
                    takePhotoIntent,
                    getString(R.string.account_edit_pick_image));

            chooserIntent.putExtra(
                    Intent.EXTRA_INITIAL_INTENTS,
                    intentList.toArray(new Parcelable[]{}));

            getActivity().startActivityForResult(chooserIntent, IMAGE_REQUEST);
        } else if (hasStorage) {
            getActivity().startActivityForResult(pickIntent, IMAGE_REQUEST);
        } else {
            getActivity().startActivityForResult(takePhotoIntent, IMAGE_REQUEST);
        }
    }

    private Bitmap getResizedBitmap(Bitmap bm, int newWidth, int newHeight, int rotation) {
        int width = bm.getWidth();
        int height = bm.getHeight();
        float scaleWidth = ((float) newWidth) / width;
        float scaleHeight = ((float) newHeight) / height;
        // CREATE A MATRIX FOR THE MANIPULATION
        Matrix matrix = new Matrix();
        // RESIZE THE BIT MAP
        matrix.postScale(scaleWidth, scaleHeight);
        if (rotation != 0) {
            matrix.postRotate(rotation);
        }

        // "RECREATE" THE NEW BITMAP
        return Bitmap.createBitmap(
                bm, 0, 0, width, height, matrix, false);
    }

    private final static int IMAGE_MAX_SIZE = 400;

    private void setAccountBitmap(Bitmap bitmap, int rotation) {
        if (bitmap.getWidth() > IMAGE_MAX_SIZE || bitmap.getHeight() > IMAGE_MAX_SIZE) {
            int width, height;
            if (bitmap.getWidth() > bitmap.getHeight()) {
                width = IMAGE_MAX_SIZE;
                height = bitmap.getHeight() * IMAGE_MAX_SIZE / bitmap.getWidth();
            } else {
                height = IMAGE_MAX_SIZE;
                width = bitmap.getWidth() * IMAGE_MAX_SIZE / bitmap.getHeight();
            }
            Bitmap resizedBitmap = getResizedBitmap(bitmap, width, height, rotation);
            bitmap.recycle();
            bitmap = resizedBitmap;
        }
        mImageView.setImageBitmap(bitmap);
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
        mAccount.setImage(stream.toByteArray());
        try {
            stream.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        updateAccountDefaultImage();
    }

    private void bindView(View view) {
        if (mAccount.getImage() != null) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(mAccount.getImage(), 0, mAccount.getImage().length);
            mImageView.setImageBitmap(bitmap);
        }

        updateAccountDefaultImage();

        if (mAccountId > 0) {
        } else if (getContext() != null) {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1, new String[]{
                    getString(R.string.account_type_cash),
                    getString(R.string.account_type_bankaccount),
                    getString(R.string.account_type_debitcard),
                    getString(R.string.account_type_creditcard),
                    getString(R.string.account_type_credit),
                    getString(R.string.account_type_investments),
                    getString(R.string.account_type_loan),
                    getString(R.string.account_type_other)
            });
            accountTypeSpinner.setAdapter(adapter);
            accountTypeSpinner.setSelection(mAccount.getType() == AccountType.Other ? 7 : mAccount.getType().ordinal());
            accountTypeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> adapterView, View view, int position, long id) {
                    if (position < 7) {
                        mAccount.setType(AccountType.fromInt(position));
                    } else {
                        mAccount.setType(AccountType.Other);
                    }
                    updateAccountDefaultImage();
                    updateAccountType();
                }

                @Override
                public void onNothingSelected(AdapterView<?> adapterView) {

                }
            });
            updateAccountType();
        }

        if (getContext() != null) {
            Spinner currencySpinner = view.findViewById(R.id.account_edit_currency);
            List<Currency> currencies = mDatabase
                    .getCurrencyDao()
                    .getAll();
            ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1);
            boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
            for (int i = 0; i < currencies.size(); ++i) {
                adapter.add(String.format("%s, %s", currencies.get(i).getISOCode(), currencies.get(i).getSuffix()));
                currencies.get(i).setPreserveDecimals(preserveDecimals);
            }
            currencySpinner.setAdapter(adapter);
            if (mCurrency != null) {
                for (int i = 0; i < currencies.size(); ++i) {
                    if (currencies.get(i) != null && mCurrency.getId() == currencies.get(i).getId()) {
                        currencySpinner.setSelection(i);
                        break;
                    }
                }
            }
            currencySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long id) {
                    mCurrency = currencies.get(pos);
                    mAccount.setCurrencyId(mCurrency.getId());
                    updateInitialBalance();
                }

                @Override
                public void onNothingSelected(AdapterView<?> adapterView) {

                }
            });
        }

        Switch stateSwitch = view.findViewById(R.id.account_edit_status);
        if (mAccountId == 0) {
            view.findViewById(R.id.account_edit_status_title).setVisibility(View.GONE);
            stateSwitch.setVisibility(View.GONE);
            view.findViewById(R.id.account_edit_status_value).setVisibility(View.GONE);
        } else {
            stateSwitch.setChecked(mAccount.isOpen());
            ((TextView) view.findViewById(R.id.account_edit_status_value)).setText(
                    mAccount.isOpen() ?
                            R.string.account_edit_state_open :
                            R.string.account_edit_state_closed
            );
            stateSwitch.setOnCheckedChangeListener((compoundButton, checked) -> {
                ((TextView) view.findViewById(R.id.account_edit_status_value)).setText(
                        checked ?
                                R.string.account_edit_state_open :
                                R.string.account_edit_state_closed
                );
                mAccount.setOpen(checked);
            });
        }

        Switch considerSwitch = view.findViewById(R.id.account_edit_consider);
        considerSwitch.setChecked(mAccount.isConsiderBalance());
        considerSwitch.setOnCheckedChangeListener((compoundButton, checked) -> mAccount.setConsiderBalance(checked));

        descriptionEditText = view.findViewById(R.id.account_edit_description);
        descriptionEditText.setText(mAccount.getDescription());
        mDisposable.add(RxTextView.textChanges(descriptionEditText).subscribe(text -> mAccount.setDescription(descriptionEditText.getText() != null ? descriptionEditText.getText().toString() : "")));

        view.findViewById(R.id.account_edit_save).setOnClickListener(v -> {
            TextInputLayout til = view.findViewById(R.id.account_edit_name_layout);
            if (StringUtils.isEmpty(mAccount.getName())) {
                til.setError(getString(R.string.account_edit_name_empty_error));
                return;
            } else {
                til.setError(null);
            }

            //Saving account
            if (mAccountId > 0) {
                if (mDatabase.getAccountDao().get(mAccountId).isConsiderBalance() != mAccount.isConsiderBalance() &&
                        getActivity() != null) {
                    PreferencesHelper.resetReview(getActivity());
                }
                mDatabase.getAccountDao().update(mAccount);
            } else {
                int accountId = (int) mDatabase.getAccountDao().add(mAccount);
                mAccount.setId(accountId);
                if (mInitialBalance.compareTo(BigDecimal.ZERO) != 0) {
                    Transaction transaction = new Transaction();
                    transaction.setAmount(mInitialBalance);
                    transaction.setAccountId(mAccount.getId());
                    transaction.setConfirmed(true);
                    transaction.setMemo(getString(R.string.account_edit_initial_balance_transaction_memo));
                    mDatabase.getTransactionDao().add(transaction);
                }
            }
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
        });
    }

    private void updateAccountDefaultImage() {
        if (mAccount.getImage() != null) {
            mClearImageButton.setVisibility(View.VISIBLE);
            return;
        }
        mClearImageButton.setVisibility(View.GONE);

        switch (mAccount.getType()) {
            case BankAccount:
                mImageView.setImageResource(R.drawable.account_type_bankaccount);
                break;
            case Cash:
                mImageView.setImageResource(R.drawable.account_type_cash);
                break;
            case Credit:
                mImageView.setImageResource(R.drawable.account_type_bankloan);
                break;
            case CreditCard:
            case DebitCard:
                mImageView.setImageResource(R.drawable.account_type_card);
                break;
            case Investments:
                mImageView.setImageResource(R.drawable.account_type_investments);
                break;
            case Loan:
                mImageView.setImageResource(R.drawable.account_type_loan);
                break;
            case Other:
                mImageView.setImageResource(R.drawable.account_type_other);
                break;
            default:
                mImageView.setImageResource(android.R.color.transparent);
                break;
        }
    }

    private void updateInitialBalance() {
        mAmountButton.setText(mCurrency.amountToText(mInitialBalance));
    }

    private void updateAccountType() {
        Class klass = null;
        try {
            klass = Class.forName(BuildConfig.APPLICATION_ID + ".Accounts." + mAccount.getType().name() + "AccountEditFragment");
        } catch (ClassNotFoundException ignored) {
        }
        FragmentManager fragmentManager = getParentFragmentManager();
        if (klass == null) {
            Fragment fragment = fragmentManager.findFragmentById(R.id.account_additional);
            if (fragment != null) {
                fragmentManager.beginTransaction().remove(fragment).commit();
            }
        } else {
            try {
                fragmentManager.beginTransaction().replace(R.id.account_additional, (Fragment) klass.newInstance()).commit();
            } catch (IllegalAccessException | java.lang.InstantiationException e) {
                e.printStackTrace();
            }
        }

    }
}
