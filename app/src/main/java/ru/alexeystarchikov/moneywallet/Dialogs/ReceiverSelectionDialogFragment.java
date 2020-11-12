package ru.alexeystarchikov.moneywallet.Dialogs;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.DialogFragment;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.reactivex.rxjava3.subjects.BehaviorSubject;
import ru.alexeystarchikov.moneywallet.dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver;
import ru.alexeystarchikov.moneywallet.domain.repository.LocationRepository;
import ru.alexeystarchikov.moneywallet.models.Receiver;
import ru.alexeystarchikov.moneywallet.models.ReceiverWithLocation;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.rxExtensions.RxSearchView;
import ru.alexeystarchikov.moneywallet.StringUtils;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class ReceiverSelectionDialogFragment extends DialogFragment {
    private static final String ARG_RECEIVER_ID = ReceiverSelectionDialogFragment.class.getName() + ".RECEIVER_ID";
    private static final String ARG_LOCATE_RECEIVER = ReceiverSelectionDialogFragment.class.getName() + ".LOCATE_RECEIVER";
    private static final String ARG_LATITUDE = ReceiverSelectionDialogFragment.class.getName() + ".LATITUDE";
    private static final String ARG_LONGITUDE = ReceiverSelectionDialogFragment.class.getName() + ".LONGITUDE";

    @Inject
    MoneyWalletDatabase database;
    @Inject
    LocationRepository locationRepository;

    @BindView(R.id.recycler_view)
    RecyclerView recyclerView;
    @BindView(R.id.toolbar)
    Toolbar toolbar;

    private Unbinder unbinder;
    private ReceiverSelectionDialogListener receiverSelectionDialogListener;
    private ReceiverAdapter adapter;
    private ClosestReceiverAdapter adapterClosest;
    private boolean locateReceiver;
    private Double latitude;
    private Double longitude;
    private LocationObserver locationObserver;

    public interface ReceiverSelectionDialogListener {
        void onReceiverSelected(Receiver receiver);
    }

    public void setOnReceiverSelectionDialogListener(ReceiverSelectionDialogListener listener) {
        receiverSelectionDialogListener = listener;
    }

    public ReceiverSelectionDialogFragment() {
    }

    public static ReceiverSelectionDialogFragment newInstance(@Nullable Receiver receiver, boolean locateReceiver, Double latitude, Double longitude) {
        return newInstance(receiver != null ? receiver.getId() : null, locateReceiver, latitude, longitude);
    }

    public static ReceiverSelectionDialogFragment newInstance(@Nullable Receiver receiver, boolean locateReceiver) {
        return newInstance(receiver, locateReceiver, null, null);
    }

    public static ReceiverSelectionDialogFragment newInstance(Integer receiverId, boolean locateReceiver) {
        return newInstance(receiverId, locateReceiver, null, null);
    }

    public static ReceiverSelectionDialogFragment newInstance(Integer receiverId, boolean locateReceiver, Double latitude, Double longitude) {
        ReceiverSelectionDialogFragment fragment = new ReceiverSelectionDialogFragment();
        Bundle args = new Bundle();
        if (receiverId != null && receiverId > 0)
            args.putInt(ARG_RECEIVER_ID, receiverId);
        args.putBoolean(ARG_LOCATE_RECEIVER, locateReceiver);
        if (latitude != null)
            args.putDouble(ARG_LATITUDE, latitude);
        if (longitude != null)
            args.putDouble(ARG_LONGITUDE, longitude);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);

            if (ActivityCompat.checkSelfPermission(
                    getActivity(),
                    Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                Bundle arguments = getArguments();
                if (arguments != null) {
                    locateReceiver = arguments.getBoolean(ARG_LOCATE_RECEIVER, false);
                    if (arguments.containsKey(ARG_LATITUDE))
                        latitude = arguments.getDouble(ARG_LATITUDE);
                    if (arguments.containsKey(ARG_LONGITUDE))
                        longitude = arguments.getDouble(ARG_LONGITUDE);
                }
            }
        }
    }

    @NonNull
    @Override
    @SuppressLint("InflateParams")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_receiver_selection, null);
        unbinder = ButterKnife.bind(this, view);
        setupDialog(view);

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .create();
    }

    private void setupDialog(View dialogView) {
        recyclerView = dialogView.findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ReceiverAdapter();
        adapterClosest = new ClosestReceiverAdapter();
        recyclerView.setAdapter(new ConcatAdapter(adapterClosest, adapter));
        BehaviorSubject<Location> locationSubject = BehaviorSubject.create();
        if (locateReceiver && getActivity() != null) {
            locationRepository.getAvailableObserver(getActivity(), latitude == null || longitude == null)
                    .doOnSuccess(observer -> {
                        locationObserver = observer;
                        locationObserver.observe(this, locationSubject::onNext);
                    })
                    .subscribe();
        }
        SearchView searchView = dialogView.findViewById(R.id.search_view);
        Location initialLocation = new Location("NULL");
        if (latitude != null && longitude != null) {
            initialLocation.setProvider("DEF");
            initialLocation.setLatitude(latitude);
            initialLocation.setLongitude(longitude);
        }
        Observable.combineLatest(
                RxSearchView.queryTextChangeEvents(searchView)
                        .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                        .distinctUntilChanged()
                        .subscribeOn(Schedulers.io())
                        .observeOn(AndroidSchedulers.mainThread())
                        .startWithItem(""),
                locationSubject
                        .startWithItem(initialLocation)
                        .doOnNext(location -> {
                            boolean hasLocation = !location.getProvider().equals("NULL");
                            latitude = hasLocation ? location.getLatitude() : null;
                            longitude = hasLocation ? location.getLongitude() : null;
                        }),
                (text, location) -> {
                    queryReceivers(text);
                    return "";
                }
        )
                .subscribe();


        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            if (preferences.getBoolean("activate_receiver_search", false)) {
                searchView.setIconified(false);
            }
        }
        toolbar.inflateMenu(R.menu.menu_receiver_selection);
        MenuItem addMenuItem = toolbar.getMenu().findItem(R.id.receiver_add);
        addMenuItem.setOnMenuItemClickListener(menuItem -> {
            //noinspection Convert2MethodRef
            ReceiverDialogFragment.Companion.edit(getParentFragmentManager(), 0)
                    .filter(x -> x != null)
                    .doOnSuccess(this::setSelectedReceiver)
                    .subscribe();
            return true;
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        if (locationObserver != null)
            locationObserver.removeObservers(this);
        receiverSelectionDialogListener = null;
        super.onDestroy();
    }

    private void queryReceivers(String searchText) {
        int shift = 0;
        if (!StringUtils.isEmpty(searchText)) {
            adapterClosest.setItems(new ArrayList<>());
        } else if (locateReceiver && latitude != null && longitude != null) {
            List<ReceiverWithLocation> receivers = database.getReceiverDao().getClosestReceivers(latitude, longitude);
            shift = receivers.size();
            adapterClosest.setLocation(latitude, longitude);
            adapterClosest.setItems(receivers);
        }
        if (getContext() != null) {
            int finalShift = shift;
            database
                    .getReceiverDao()
                    .getAll(searchText)
                    .observe(this, list -> {
                        adapter.setItems(list);
                        if (getArguments() != null && getArguments().containsKey(ARG_RECEIVER_ID) && list != null) {
                            int id = getArguments().getInt(ARG_RECEIVER_ID);
                            for (int i = 0; i < list.size(); ++i) {
                                if (list.get(i).getId() == id) {
                                    recyclerView.scrollToPosition(i + finalShift);
                                    break;
                                }
                            }
                        }
                    });
        }
    }

    private void setSelectedReceiver(Receiver receiver) {
        if (receiverSelectionDialogListener != null) {
            receiverSelectionDialogListener.onReceiverSelected(receiver);
            dismiss();
        }
    }

    private class ReceiverHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {
        private TextView nameTextView;
        private Receiver receiver;

        ReceiverHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_simple_receiver, parent, false));

            itemView.setOnClickListener(this);
            nameTextView = itemView.findViewById(R.id.receiver_name);
        }

        public void bind(Receiver receiver) {
            this.receiver = receiver;
            nameTextView.setText(this.receiver.getName());
        }

        @Override
        public void onClick(View view) {
            setSelectedReceiver(receiver);
        }
    }

    private class ReceiverAdapter extends RecyclerView.Adapter<ReceiverHolder> {
        private List<Receiver> receivers = new ArrayList<>();

        @Override
        public int getItemCount() {
            return receivers.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ReceiverHolder holder, int position) {
            Receiver receiver = receivers.get(position);
            holder.bind(receiver);
        }

        @NonNull
        @Override
        public ReceiverHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ReceiverHolder(layoutInflater, parent);
        }

        void setItems(List<Receiver> receivers) {
            this.receivers.clear();
            this.receivers.addAll(receivers);
            notifyDataSetChanged();
        }
    }

    private class ClosestReceiverHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {
        private static final int KILOMETER_DISTANCE = 1200;

        private TextView nameTextView;
        private TextView distanceTextView;
        private ReceiverWithLocation receiver;

        ClosestReceiverHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_closest_receiver, parent, false));

            itemView.setOnClickListener(this);
            nameTextView = itemView.findViewById(R.id.receiver_name);
            distanceTextView = itemView.findViewById(R.id.distance);
        }

        public void bind(ReceiverWithLocation receiver, double latitude, double longitude) {
            this.receiver = receiver;
            nameTextView.setText(this.receiver.getName());
            double d = getDistance(receiver.getLatitude(), receiver.getLongitude(), latitude, longitude);
            if (d < KILOMETER_DISTANCE) {
                distanceTextView.setText(getString(R.string.receiver_distance_meters, (int) d));
            } else {
                distanceTextView.setText(getString(R.string.receiver_distance_kilometers, d / 1000d));
            }
        }

        @Override
        public void onClick(View view) {
            Receiver r = new Receiver();
            r.setId(receiver.getId());
            r.setName(receiver.getName());
            r.setDescription(receiver.getDescription());
            setSelectedReceiver(r);
        }

        private double getDistance(double lat1, double lon1, double lat2, double lon2) {
            double R = 6371e3; // metres
            double f1 = lat1 * Math.PI / 180; // φ, λ in radians
            double f2 = lat2 * Math.PI / 180;
            double df = (lat2 - lat1) * Math.PI / 180;
            double dl = (lon2 - lon1) * Math.PI / 180;

            double a = Math.sin(df / 2) * Math.sin(df / 2) +
                    Math.cos(f1) * Math.cos(f2) *
                            Math.sin(dl / 2) * Math.sin(dl / 2);
            double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

            return R * c; // in metres
        }
    }

    private class ClosestReceiverAdapter extends RecyclerView.Adapter<ClosestReceiverHolder> {
        private List<ReceiverWithLocation> receivers = new ArrayList<>();
        private Double latitude;
        private Double longitude;

        @Override
        public int getItemCount() {
            return receivers.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ClosestReceiverHolder holder, int position) {
            ReceiverWithLocation receiver = receivers.get(position);
            holder.bind(receiver, latitude, longitude);
        }

        @NonNull
        @Override
        public ClosestReceiverHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ClosestReceiverHolder(layoutInflater, parent);
        }

        void setItems(List<ReceiverWithLocation> receivers) {
            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new ReceiverDiffCallback(receivers, this.receivers));
            this.receivers = receivers;
            diffResult.dispatchUpdatesTo(this);
        }

        void setLocation(double latitude, double longitude) {
            this.latitude = latitude;
            this.longitude = longitude;
            notifyDataSetChanged();
        }

        private class ReceiverDiffCallback extends DiffUtil.Callback {
            List<ReceiverWithLocation> oldList;
            List<ReceiverWithLocation> newList;

            ReceiverDiffCallback(List<ReceiverWithLocation> newPersons, List<ReceiverWithLocation> oldPersons) {
                this.newList = newPersons;
                this.oldList = oldPersons;
            }

            @Override
            public int getOldListSize() {
                return oldList != null ? oldList.size() : 0;
            }

            @Override
            public int getNewListSize() {
                return newList != null ? newList.size() : 0;
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return oldList.get(oldItemPosition).getId() == newList.get(newItemPosition).getId();
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                return oldList.get(oldItemPosition).getName()
                        .equals(newList.get(newItemPosition).getName());
            }

            @Nullable
            @Override
            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
                //you can return particular field for changed item.
                return super.getChangePayload(oldItemPosition, newItemPosition);
            }
        }
    }
}
