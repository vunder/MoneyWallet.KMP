package ru.alexeystarchikov.moneywallet;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.ActivityResultRegistry;
import androidx.activity.result.contract.ActivityResultContract;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.ActionBar;
import androidx.exifinterface.media.ExifInterface;

import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Parcelable;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.selection.ItemDetailsLookup;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.selection.StorageStrategy;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.microsoft.appcenter.crashes.Crashes;
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog;

import org.jetbrains.annotations.NotNull;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.models.TransactionImage;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.MyStableIdKeyProvider;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;

public class TransactionImagesFragment extends Fragment implements OnBackPressed {
    private static final int IMAGE_MAX_SIZE = 1024 * 1024;//1Mb
    private static final int IMAGE_RECOMMENDED_SIZE = 200 * 1024;//200Kb

    public static TransactionImagesFragment newInstance() {
        return new TransactionImagesFragment();
    }

    @Inject
    ViewModelProvider.Factory mViewModelFactory;

    @BindView(R.id.recycler_view)
    RecyclerView recyclerView;

    private TransactionEditViewModel viewModel;
    private Unbinder unbinder;
    private ImagesAdapter adapter;
    private SelectionTracker<Long> tracker;
    private boolean selectionMode = false;
    private Menu menu;
    private LifecycleObserver observer;
    private PictureLifecycleObserver pictureObserver;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            ((App) activity.getApplication()).getAppComponent().inject(this);
            if (mViewModelFactory != null) {
                viewModel = new ViewModelProvider(activity, mViewModelFactory).get(TransactionEditViewModel.class);
            } else {
                viewModel = new ViewModelProvider(activity).get(TransactionEditViewModel.class);
            }
            observer = new LifecycleObserver(
                    activity.getActivityResultRegistry(),
                    allow -> {
                        if (allow)
                            pictureObserver.requestPicture();
                    }
            );
            getLifecycle().addObserver(observer);
            pictureObserver = new PictureLifecycleObserver(
                    activity.getActivityResultRegistry(),
                    data -> {
                        if (data != null)
                            processPictureIntent(data);
                    }
            );
            getLifecycle().addObserver(pictureObserver);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        View view = inflater.inflate(R.layout.fragment_transaction_images, container, false);

        unbinder = ButterKnife.bind(this, view);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            int orientation = getResources().getConfiguration().orientation;
            GridLayoutManager layout = new GridLayoutManager(activity, orientation == Configuration.ORIENTATION_PORTRAIT ? 2 : 4);
            recyclerView.setLayoutManager(layout);
            adapter = new ImagesAdapter(
                    pos -> {
                        if (!selectionMode) {
                            TransactionImage transactionImage = adapter.images.get((int) pos);
                            viewImage(transactionImage, activity);
                        }
                    },
                    pos -> {
                        if (!selectionMode) {
                            selectionMode = true;
                            tracker.select(pos);
                        }
                    }
            );
            recyclerView.setAdapter(adapter);

            tracker = new SelectionTracker.Builder<>(
                    "mySelection",
                    recyclerView,
                    new MyStableIdKeyProvider(recyclerView),
                    new ItemDetailsLookup<Long>() {
                        @Nullable
                        @Override
                        public ItemDetails<Long> getItemDetails(@NonNull MotionEvent e) {
                            View view = recyclerView.findChildViewUnder(e.getX(), e.getY());
                            if (view != null) {
                                RecyclerView.ViewHolder vh = recyclerView.getChildViewHolder(view);
                                if (vh != null) {
                                    return new ItemDetailsLookup.ItemDetails<Long>() {
                                        @Override
                                        public int getPosition() {
                                            return vh.getBindingAdapterPosition();
                                        }

                                        @Override
                                        public Long getSelectionKey() {
                                            return vh.getItemId();
                                        }

//                                        @Override
//                                        public boolean inSelectionHotspot(@NonNull MotionEvent e) {
//                                            return selectionMode;
//                                        }
//
//                                        @Override
//                                        public boolean inDragRegion(@NonNull MotionEvent e) {
//                                            return false;
//                                        }
                                    };
                                }
                            }
                            return null;
                        }
                    },
                    StorageStrategy.createLongStorage()
            ).withSelectionPredicate(new SelectionTracker.SelectionPredicate<Long>() {
                @Override
                public boolean canSetStateForKey(@NonNull Long key, boolean nextState) {
                    return selectionMode;
                }

                @Override
                public boolean canSetStateAtPosition(int position, boolean nextState) {
                    return selectionMode;
                }

                @Override
                public boolean canSelectMultiple() {
                    return true;
                }
            }).build();
            tracker.addObserver(new SelectionTracker.SelectionObserver<Long>() {
                @Override
                public void onItemStateChanged(@NonNull Long key, boolean selected) {
                    if (!tracker.hasSelection()) {
                        selectionMode = false;
                    }
                    updateSelectionMode();
                }
            });
            adapter.setTracker(tracker);
        }

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel.images().observe(getViewLifecycleOwner(), adapter::setItems);
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_transaction_images, menu);
        this.menu = menu;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.menu_image_add:
                selectImage();
                return true;
            case R.id.menu_image_delete:
                if (tracker.hasSelection() && getContext() != null) {
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.transaction_editor_images_delete_title)
                            .setMessage(getString(R.string.transaction_editor_images_delete_message, tracker.getSelection().size()))
                            .setNegativeButton(R.string.dialog_no, null)
                            .setPositiveButton(R.string.budget_delete, (di, w) -> {
                                List<TransactionImage> images = new ArrayList<>();
                                for (long pos : tracker.getSelection()) {
                                    images.add(adapter.images.get((int) pos));
                                }
                                tracker.clearSelection();
                                viewModel.deleteImages(images);
                            })
                            .show();
                }
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onBackPressed() {
        if (selectionMode) {
            int[] positions = new int[tracker.getSelection().size()];
            int i = 0;
            for (long pos : tracker.getSelection()) {
                positions[i++] = (int) pos;
            }
            selectionMode = false;
            tracker.clearSelection();
            for (int pos : positions) {
                adapter.notifyItemChanged(pos);
            }

            return false;
        }
        return true;
    }

    private void processPictureIntent(@NonNull Intent data) {
        Bundle extras = data.getExtras();
        if (extras != null && extras.containsKey("data")) {
            Bitmap selectedImage = (Bitmap) data.getExtras().get("data");
            if (selectedImage != null) {
                addBitmap(selectedImage, 0);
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
                    CrashesHelper.logError(e, "TransactionImagesFragment.processPictureIntent.from-stream");
                    rotation = 0;
                }
                if (bitmap != null) {
                    addBitmap(bitmap, rotation);
                }
            }
        }
    }

    private void updateSelectionMode() {
        if (getActivity() == null)
            return;
        ActionBar actionBar = ((SingleFragmentActivity) getActivity()).getSupportActionBar();
        if (actionBar == null)
            return;

        actionBar.setTitle(!selectionMode
                ? getString(R.string.transaction_editor_images)
                : Integer.toString(tracker.getSelection().size())
        );
        actionBar.setHomeAsUpIndicator(!selectionMode ? R.drawable.ic_arrow_back_black_24dp : R.drawable.ic_clear_black_24dp);
        if (menu != null) {
            menu.findItem(R.id.menu_image_add).setVisible(!selectionMode);
            menu.findItem(R.id.menu_image_delete).setVisible(selectionMode);
        }
    }

    private void selectImage() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }

        boolean hasCamera = ActivityCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        boolean hasStorage = ActivityCompat.checkSelfPermission(activity, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        if (!hasCamera || !hasStorage) {
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA);
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_EXTERNAL_STORAGE);
            observer.requestPermissions();
        } else {
            pictureObserver.requestPicture();
        }
    }

    private void addBitmap(Bitmap bitmap, int rotation) {
        byte[] bytes = ImageResizeTask.bitmapToJPEGByteArray(bitmap);

        if (bytes != null) {
            if (bytes.length > IMAGE_RECOMMENDED_SIZE) {
                //Need to reduce size
                reduceImageSize(bitmap, bytes.length, rotation).doOnSuccess(viewModel::addImage).subscribe();
            } else {
                viewModel.addImage(bytes);
                bitmap.recycle();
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

    private Maybe<byte[]> reduceImageSize(Bitmap bitmap, int currentSize, int rotation) {
        return Maybe.create(source -> {
            if (getContext() != null) {
                new AlertDialog.Builder(getContext())
                        .setTitle(R.string.transaction_editor_images_need_to_resize_title)
                        .setMessage(getString(R.string.transaction_editor_images_need_to_resize_message, currentSize / 1024f / 1024f, IMAGE_RECOMMENDED_SIZE / 1024f, IMAGE_MAX_SIZE / 1024f / 1024f))
                        .setNegativeButton(R.string.transaction_editor_images_need_to_resize_reject, (dialogInterface, what) -> source.onComplete())
                        .setPositiveButton(getString(R.string.transaction_editor_images_need_to_resize_resize_max, IMAGE_MAX_SIZE / 1024f / 1024f), (dialogInterface, what) -> {
                            ImageResizeTask task = new ImageResizeTask(IMAGE_MAX_SIZE, rotation, x -> new AlertDialog.Builder(getContext())
                                    .setTitle(getString(R.string.transaction_editor_images_need_to_resize_resized, x.length / 1024f / 1024f))
                                    .setPositiveButton(R.string.dialog_ok, (d, w) -> source.onSuccess(x))
                                    .show());
                            task.execute(bitmap);
                        })
                        .setNeutralButton(getString(R.string.transaction_editor_images_need_to_resize_resize_rec, IMAGE_RECOMMENDED_SIZE / 1024f), (dialogInterface, what) -> {
                            ImageResizeTask task = new ImageResizeTask(IMAGE_RECOMMENDED_SIZE, rotation, x -> new AlertDialog.Builder(getContext())
                                    .setTitle(getString(R.string.transaction_editor_images_need_to_resize_resized, x.length / 1024f / 1024f))
                                    .setPositiveButton(R.string.dialog_ok, (d, w) -> source.onSuccess(x))
                                    .show());
                            task.execute(bitmap);
                        })
                        .setCancelable(true)
                        .show();
            } else {
                new ImageResizeTask(IMAGE_MAX_SIZE, rotation, source::onSuccess).execute(bitmap);
            }
        });
    }

    private void viewImage(TransactionImage transactionImage, Activity activity) {
        if (transactionImage.getImage() == null)
            return;

        String filename = transactionImage.getId() + ".jpg";

        File imagesFolder = new File(activity.getFilesDir().getPath() + "/images");
        if (!imagesFolder.exists()) {
            if (!imagesFolder.mkdir()) {
                return;
            }
        } else {
            File[] files = imagesFolder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (!file.delete()) {
                        Log.e(this.getClass().getSimpleName(), "Not able to delete file " + file.getName());
                    }
                }
            }
        }

        try {
            FileOutputStream os = new FileOutputStream(imagesFolder.getPath() + "/" + filename);
            os.write(transactionImage.getImage(), 0, transactionImage.getImage().length);
            os.close();
        } catch (Exception e) {
            Map<String, String> properties = new HashMap<String, String>() {{
                put("Source", "TransactionImagesFragment.viewImage");
                put("filename", filename);
                put("imagesFolder", imagesFolder.getPath());
            }};
            Crashes.trackError(e, properties, Collections.singletonList(ErrorAttachmentLog.attachmentWithBinary(transactionImage.getImage(), "image.img", "image/png")));
            return;
        }

        File file = new File(imagesFolder, filename);
        Uri uri = FileProvider.getUriForFile(activity, BuildConfig.APPLICATION_ID, file);
        Intent shareIntent = new Intent()
                .setAction(Intent.ACTION_VIEW)
                .setDataAndType(uri, "image/*")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        activity.startActivity(shareIntent);
    }

    private static class ImageViewHolder extends RecyclerView.ViewHolder {
        interface OnClick {
            void onClick(long pos);
        }

        private AppCompatImageView iv;
        private TextView tv;

        ImageViewHolder(@NonNull LayoutInflater inflater, ViewGroup parent, OnClick clickListener, OnClick longClickListener) {
            super(inflater.inflate(R.layout.list_item_transaction_image, parent, false));

            itemView.setOnClickListener(v -> clickListener.onClick(getBindingAdapterPosition()));
            itemView.setOnLongClickListener(v -> {
                longClickListener.onClick(getBindingAdapterPosition());
                return true;
            });

            iv = itemView.findViewById(R.id.image);
            tv = itemView.findViewById(R.id.image_text);
        }

        void bind(@NonNull TransactionImage image, boolean active) {
            if (image.getImage() != null) {
                Bitmap bitmap = BitmapFactory.decodeByteArray(image.getImage(), 0, image.getImage().length);
                iv.setImageBitmap(bitmap);
                tv.setText(String.format(Locale.getDefault(), "Width=%d Height=%d", bitmap.getWidth(), bitmap.getHeight()));
            }
            itemView.setActivated(active);
        }
    }

    private class ImagesAdapter extends RecyclerView.Adapter<ImageViewHolder> {
        private List<TransactionImage> images = new ArrayList<>();
        private SelectionTracker<Long> mTracker;
        private ImageViewHolder.OnClick clickListener;
        private ImageViewHolder.OnClick longClickListener;

        ImagesAdapter(ImageViewHolder.OnClick clickListener, ImageViewHolder.OnClick longClickListener) {
            this.clickListener = clickListener;
            this.longClickListener = longClickListener;
            // setHasStableIds(true);
        }

        void setTracker(SelectionTracker<Long> tracker) {
            mTracker = tracker;
        }

        @NonNull
        @Override
        public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ImageViewHolder(layoutInflater, parent, clickListener, longClickListener);
        }

        @Override
        public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
            holder.bind(images.get(position), mTracker != null && mTracker.isSelected((long) position));
        }

        @Override
        public int getItemCount() {
            return images.size();
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        void setItems(List<TransactionImage> images) {
            this.images.clear();
            this.images.addAll(images);
            notifyDataSetChanged();
        }
    }

    static class ImageResizeTask extends AsyncTask<Bitmap, Void, byte[]> {
        interface OnResizeListener {
            void onResize(byte[] bytes);
        }

        private int desiredSize;
        private int rotation;
        private OnResizeListener listener;

        ImageResizeTask(int desiredSize, int rotation, @NotNull OnResizeListener listener) {
            this.desiredSize = desiredSize;
            this.rotation = rotation;
            this.listener = listener;
        }

        @Override
        protected byte[] doInBackground(Bitmap... bitmaps) {
            return doResize(bitmaps[0]);
        }

        @Override
        protected void onPostExecute(byte[] bytes) {
            super.onPostExecute(bytes);
            this.listener.onResize(bytes);
        }

        private byte[] doResize(Bitmap bitmap) {
            byte[] bytes;
            float scale = 0.9f;
            do {
                //Reducing by 10% until we'd fix image size limit
                Bitmap reducedBitmap = reduceSize(bitmap, scale);
                bytes = bitmapToJPEGByteArray(reducedBitmap);
                reducedBitmap.recycle();
                scale *= 0.9;
            } while (bytes.length > desiredSize);
            bitmap.recycle();
            return bytes;
        }

        /**
         * Scaled resize
         *
         * @param bitmap Source bitmap
         * @param scale  Desired scale: <1 - reduce size, >1 - enlarge size
         * @return Resized bitmap
         */
        private Bitmap reduceSize(Bitmap bitmap, float scale) {
            int width = bitmap.getWidth();
            int height = bitmap.getHeight();
            // CREATE A MATRIX FOR THE MANIPULATION
            Matrix matrix = new Matrix();
            // RESIZE THE BIT MAP
            matrix.postScale(scale, scale);
            if (rotation != 0)
                matrix.postRotate(rotation);

            // "RECREATE" THE NEW BITMAP
            return Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, false);
        }

        static byte[] bitmapToJPEGByteArray(Bitmap bitmap) {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream);
            byte[] bytes = stream.toByteArray();
            try {
                stream.close();
            } catch (IOException e) {
                bytes = null;
                CrashesHelper.logError(e, "TransactionImagesFragment.bitmapToJPEGByteArray");
            }
            return bytes;
        }
    }

    static class LifecycleObserver implements DefaultLifecycleObserver {
        private ActivityResultRegistry registry;
        private ActivityResultCallback<Boolean> callback;
        private ActivityResultLauncher<String[]> permissionsLauncher;

        LifecycleObserver(ActivityResultRegistry registry, ActivityResultCallback<Boolean> callback) {
            this.registry = registry;
            this.callback = callback;
        }

        @Override
        public void onCreate(@NonNull LifecycleOwner owner) {
            permissionsLauncher = registry.register(
                    this.getClass().getSimpleName() + ".TransactionImagesPermissions",
                    owner,
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    map -> callback.onActivityResult(map.containsValue(true))
            );
        }

        void requestPermissions() {
            permissionsLauncher.launch(new String[]{Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE});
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

    static class PictureLifecycleObserver implements DefaultLifecycleObserver {
        private ActivityResultRegistry registry;
        private ActivityResultCallback<Intent> callback;
        private ActivityResultLauncher<Void> launcher;

        PictureLifecycleObserver(ActivityResultRegistry registry, ActivityResultCallback<Intent> callback) {
            this.registry = registry;
            this.callback = callback;
        }

        @Override
        public void onCreate(@NonNull LifecycleOwner owner) {
            launcher = registry.register(this.getClass().getSimpleName() + ".TransactionImagesPicture", owner, new PictureContract(), callback);
        }

        void requestPicture() {
            launcher.launch(null);
        }
    }
}
