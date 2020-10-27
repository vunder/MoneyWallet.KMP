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

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContract;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;

import android.os.Parcelable;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import com.microsoft.appcenter.crashes.Crashes;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.exifinterface.media.ExifInterface;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import kotlin.Unit;
import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditBinding;
import ru.alexeystarchikov.moneywallet.models.AccountType;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.rxExtensions.RxTextView;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.ViewModels.AccountEditViewModel;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper;
import ru.alexeystarchikov.moneywallet.rxExtensions.RxView;

public class AccountEditFragment extends Fragment {
    private static final String ARG_ACCOUNT_ID = "ACCOUNT_ID";

    public static AccountEditFragment newInstance(int accountId) {
        AccountEditFragment fragment = new AccountEditFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_ACCOUNT_ID, accountId);
        fragment.setArguments(args);
        return fragment;
    }

    @Inject
    MoneyWalletDatabase database;
    @Inject
    ViewModelProvider.Factory viewModelFactory;

    private FragmentAccountEditBinding binding;
    private AccountEditViewModel viewModel;
    private List<Currency> currencies;
    private ActivityResultLauncher<String[]> permissionsObserver;
    private ActivityResultLauncher<Void> pictureObserver;

    private AccountEditFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setHasOptionsMenu(true);
        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            viewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(AccountEditViewModel.class);
            permissionsObserver = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                map -> {
                    if (map.containsValue(true))
                        pictureObserver.launch(null);
                }
            );
            pictureObserver = registerForActivityResult(
                new PictureContract(),
                data -> {
                    if (data != null)
                        processPictureIntent(data);
                }
            );
        }

        int accountId = getArguments() != null ? getArguments().getInt(ARG_ACCOUNT_ID, 0) : 0;
        viewModel.init(getContext(), accountId);

        if (getActivity() != null) {
            if (accountId > 0) {
                getActivity().setTitle(R.string.account_edit_title);
            } else {
                getActivity().setTitle(R.string.account_create_title);
            }
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentAccountEditBinding.inflate(inflater, container, false);

        if (getContext() != null) {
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
            binding.type.setAdapter(adapter);
        }

        RxTextView.textChanges(binding.name).distinctUntilChanged().doOnNext(viewModel::setName).subscribe();
        RxTextView.textChanges(binding.description).distinctUntilChanged().doOnNext(viewModel::setDescription).subscribe();
        RxView.clickEvents(binding.image).doOnNext(x -> selectImage()).subscribe();
        RxView.clickEvents(binding.clearImageButton).doOnNext(x -> viewModel.setImage(null)).subscribe();
        binding.status.setOnCheckedChangeListener((v, x) -> viewModel.setOpened(x));
        binding.consider.setOnCheckedChangeListener((v, x) -> viewModel.setConsidered(x));
        RxView.clickEvents(binding.initialBalance).doOnNext(x -> initialBalanceClick()).subscribe();
        binding.type.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                viewModel.setType(position < 7 ? AccountType.fromInt(position) : AccountType.Other);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {

            }
        });
        binding.currency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                viewModel.setCurrency(currencies.get(position));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {

            }
        });
        RxView.clickEvents(binding.save).doOnNext(x -> saveClick()).subscribe();

        currencies = database
            .getCurrencyDao()
            .getAll();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1);
        for (int i = 0; i < currencies.size(); ++i) {
            adapter.add(String.format("%s, %s", currencies.get(i).getISOCode(), currencies.get(i).getSuffix()));
        }
        binding.currency.setAdapter(adapter);

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel.editMode().observe(getViewLifecycleOwner(), editMode -> {
            binding.initialBalance.setVisibility(editMode ? View.GONE : View.VISIBLE);
            binding.initialBalanceTitle.setVisibility(editMode ? View.GONE : View.VISIBLE);
            binding.type.setVisibility(editMode ? View.GONE : View.VISIBLE);
            binding.typeTitle.setVisibility(editMode ? View.GONE : View.VISIBLE);
            if (!editMode) {
                binding.statusTitle.setVisibility(View.GONE);
                binding.status.setVisibility(View.GONE);
                binding.statusValue.setVisibility(View.GONE);
            }
        });
        viewModel.name().observe(getViewLifecycleOwner(), text -> {
            String oldText = binding.name.getText() != null ? binding.name.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                binding.name.setText(text);
                if (!StringUtils.isEmpty(text)) {
                    binding.nameLayout.setError(null);
                }
            }
        });
        viewModel.type().observe(getViewLifecycleOwner(), type -> {
            binding.type.setSelection(type.ordinal());
            updateAccountTypeView();
            updateAccountImage();
        });
        viewModel.initialBalanceText().observe(getViewLifecycleOwner(), binding.initialBalance::setText);
        viewModel.opened().observe(getViewLifecycleOwner(), flag -> {
            binding.status.setChecked(flag);
            binding.statusValue.setText(flag
                ? R.string.account_edit_state_open
                : R.string.account_edit_state_closed
            );
            binding.statusTitle.setVisibility(View.GONE);
        });
        viewModel.considered().observe(getViewLifecycleOwner(), binding.consider::setChecked);
        viewModel.description().observe(getViewLifecycleOwner(), text -> {
            String oldText = binding.description.getText() != null ? binding.description.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                binding.description.setText(text);
            }
        });
        viewModel.image().observe(getViewLifecycleOwner(), x -> updateAccountImage());
        viewModel.currency().observe(getViewLifecycleOwner(), currency -> {
            for (int i = 0; i < currencies.size(); ++i) {
                if (currencies.get(i) != null && currency.getId() == currencies.get(i).getId()) {
                    binding.currency.setSelection(i);
                    break;
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        binding = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        permissionsObserver.unregister();
        pictureObserver.unregister();
    }

    private void selectImage() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }

        boolean hasCamera = ActivityCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        boolean hasStorage = ActivityCompat.checkSelfPermission(activity, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        if (!hasCamera && !hasStorage) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA) || ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_EXTERNAL_STORAGE)) {
                new AlertDialog.Builder(activity)
                    .setTitle(R.string.dialog_permissions_image_select_request_title)
                    .setMessage(R.string.dialog_permissions_image_select_request_message)
                    .setPositiveButton(R.string.dialog_permissions_request, (di, w) -> requestPicturePermissions())
                    .setNegativeButton(R.string.dialog_permissions_deny, null)
                    .show();
            } else {
                requestPicturePermissions();
            }
        } else {
            pictureObserver.launch(null);
        }
    }

    private void initialBalanceClick() {
        if (getActivity() == null)
            return;

        AmountDialogFragment dialog = AmountDialogFragment.Companion.newInstance(viewModel.getInitialBalance(), viewModel.getCurrency(), false);
        dialog.setAmountDialogListener(x -> {
            viewModel.setInitialBalance(x);
            return Unit.INSTANCE;
        });
        dialog.show(getActivity().getSupportFragmentManager(), "InitialBalanceEditDialog");
    }

    private void saveClick() {
        if (StringUtils.isEmpty(viewModel.getName())) {
            binding.nameLayout.setError(getString(R.string.account_edit_name_empty_error));
            return;
        } else {
            binding.nameLayout.setError(null);
        }

        viewModel.save(getContext());
        if (viewModel.getInitialBalance().compareTo(BigDecimal.ZERO) != 0) {
            WidgetHelper.updateAllWidgets(getContext());
        }

        if (getActivity() != null) {
            getActivity().onBackPressed();
        }
    }

    private void requestPicturePermissions() {
        permissionsObserver.launch(new String[]{Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE});
    }

    private void processPictureIntent(@NonNull Intent data) {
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
                    CrashesHelper.logError(e, "AccountEditFragment.processPictureIntent.from-stream");
                    rotation = 0;
                }
                if (bitmap != null) {
                    setAccountBitmap(bitmap, rotation);
                }
            }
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
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
        viewModel.setImage(stream.toByteArray());
        try {
            stream.close();
        } catch (IOException e) {
            CrashesHelper.logError(e, "AccountEditFragment.setAccountBitmap.close-stream");
        }
    }

    private void updateAccountImage() {
        if (viewModel.getImage() != null) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(viewModel.getImage(), 0, viewModel.getImage().length);
            binding.image.setImageBitmap(bitmap);
            binding.clearImageButton.setVisibility(View.VISIBLE);
            return;
        }
        binding.clearImageButton.setVisibility(View.GONE);

        switch (viewModel.getType()) {
            case BankAccount:
                binding.image.setImageResource(R.drawable.account_type_bankaccount);
                break;
            case Cash:
                binding.image.setImageResource(R.drawable.account_type_cash);
                break;
            case Credit:
                binding.image.setImageResource(R.drawable.account_type_bankloan);
                break;
            case CreditCard:
            case DebitCard:
                binding.image.setImageResource(R.drawable.account_type_card);
                break;
            case Investments:
                binding.image.setImageResource(R.drawable.account_type_investments);
                break;
            case Loan:
                binding.image.setImageResource(R.drawable.account_type_loan);
                break;
            case Other:
                binding.image.setImageResource(R.drawable.account_type_other);
                break;
            default:
                binding.image.setImageResource(android.R.color.transparent);
                break;
        }
    }

    private void updateAccountTypeView() {
        Class<?> klass = null;
        try {
            klass = Class.forName(BuildConfig.APPLICATION_ID + ".Accounts." + viewModel.getType().name() + "EditFragment");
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
                Map<String, String> properties = new HashMap<String, String>() {{
                    put("Source", "AccountEditFragment.updateAccountTypeView");
                    put("ViewType", viewModel.getType().name());
                }};
                properties.put("klass", klass.getName());
                Crashes.trackError(e, properties, null);
            }
        }

    }

    static class PictureContract extends ActivityResultContract<Void, Intent> {
        @NonNull
        @Override
        public Intent createIntent(@NonNull Context context, Void input) {
            boolean hasCamera = ActivityCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
            boolean hasStorage = ActivityCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;

            List<Intent> intentList = new ArrayList<>();

            Intent pickIntent = new Intent(Intent.ACTION_PICK,
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            Intent takePhotoIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

            if (hasStorage && hasCamera) {
                addIntentsToList(context, intentList, pickIntent);
                addIntentsToList(context, intentList, takePhotoIntent);

                Intent chooserIntent = Intent.createChooser(
                    takePhotoIntent,
                    context.getString(R.string.account_edit_pick_image));

                chooserIntent.putExtra(
                    Intent.EXTRA_INITIAL_INTENTS,
                    intentList.toArray(new Parcelable[]{}));

                return chooserIntent;
            } else if (hasStorage) {
                return pickIntent;
            } else {
                return takePhotoIntent;
            }
        }

        @Override
        public Intent parseResult(int resultCode, @Nullable Intent intent) {
            return resultCode == Activity.RESULT_OK ? intent : null;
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
    }
}
