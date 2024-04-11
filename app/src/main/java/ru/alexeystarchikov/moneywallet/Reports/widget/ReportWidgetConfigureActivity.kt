package ru.alexeystarchikov.moneywallet.Reports.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.MenuProvider
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import androidx.work.Data
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import com.brandongogetap.stickyheaders.StickyLayoutManager
import com.brandongogetap.stickyheaders.exposed.StickyHeader
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import com.jaredrummler.android.colorpicker.ColorPickerDialog
import com.jaredrummler.android.colorpicker.ColorPickerDialogListener
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.widget.renders.BarChartRenderInterface
import ru.alexeystarchikov.moneywallet.Reports.widget.renders.LineChartRenderInterface
import ru.alexeystarchikov.moneywallet.Reports.widget.renders.PieChartRenderInterface
import ru.alexeystarchikov.moneywallet.databinding.ReportWidgetConfigureBinding
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper
import javax.inject.Inject

@AndroidEntryPoint
class ReportWidgetConfigureActivity : AppCompatActivity(), ColorPickerDialogListener, MenuProvider {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var glanceId: GlanceId
    private var _color = Color.TRANSPARENT
    private var _mode = -1
    private var _config: String? = null
    private var _class: String? = null
    private var adapter: ReportAdapter? = null
    private lateinit var binding: ReportWidgetConfigureBinding

    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(
            AppLanguageHelper.changeLanguage(
                newBase ?: this.applicationContext
            )
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AppThemeHelper.changeTheme(this)
        setResult(RESULT_CANCELED)
        binding = ReportWidgetConfigureBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setTitle(R.string.widget_report_title)

        addMenuProvider(this)

        // Find the widget id from the intent.
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // If this activity was started with an intent without an app widget ID, finish with an error.
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
        }

        glanceId = GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId)
    }

    override fun onStart() {
        super.onStart()
        updateView()
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_report_widget, menu)
        //        menu.findItem(R.id.save).setEnabled(false);
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        if (menuItem.itemId == R.id.save) {
            val reportItem = adapter!!.currentReportItem
            if (reportItem != null) {
                CoroutineScope(Dispatchers.IO).launch {
                    val glanceId =
                        GlanceAppWidgetManager(this@ReportWidgetConfigureActivity).getGlanceIdBy(
                            appWidgetId
                        )
                    updateAppWidgetState(this@ReportWidgetConfigureActivity, glanceId) {
                        it[ReportWidget.NAME_KEY] = reportItem.Presenter.name
                        if (reportItem.Presenter.configName.isNullOrBlank())
                            it.remove(ReportWidget.CONFIG_KEY)
                        else
                            it[ReportWidget.CONFIG_KEY] = reportItem.Presenter.configName
                        it[ReportWidget.CLASS_KEY] = reportItem.Presenter.reportType.name
                        it[ReportWidget.VIEW_TYPE_KEY] = reportItem.mode
                        it[ReportWidget.BACKGROUND_COLOR_KEY] = _color
                    }

                    launchReportUpdater(this@ReportWidgetConfigureActivity, appWidgetId)

                    val resultValue = Intent()
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    setResult(RESULT_OK, resultValue)
                    finish()
                }
            }
            return true
        } else if (menuItem.itemId == R.id.color) {
            ColorPickerDialog.newBuilder()
                .setShowAlphaSlider(true)
                .setColor(_color)
                .show(this)
            return true
        }
        return false
    }

    override fun onColorSelected(dialogId: Int, color: Int) {
        binding.reportsRecyclerView.setBackgroundColor(color)
        _color = color
    }

    override fun onDialogDismissed(dialogId: Int) {}

    private fun updateView() {
        val viewModel = ViewModelProvider(this, viewModelFactory)[ReportsViewModel::class.java]
        viewModel.initialize(this)
        adapter = ReportAdapter(null)
        lifecycleScope.launch {
            updateAppWidgetState(this@ReportWidgetConfigureActivity, glanceId) {
                _class = it[ReportWidget.CLASS_KEY]
                _config = it[ReportWidget.CONFIG_KEY]
                _mode = it[ReportWidget.VIEW_TYPE_KEY] ?: -1
                _color = it[ReportWidget.BACKGROUND_COLOR_KEY] ?: Color.TRANSPARENT
            }
            binding.reportsRecyclerView.setBackgroundColor(_color)

            viewModel.reports.collect { reports ->
                adapter!!.setItems(reports)
                if (!_class.isNullOrBlank() || !_config.isNullOrBlank()) {
                    for (i in adapter!!.mItems.indices) {
                        if (adapter!!.mItems[i] is ReportItem) {
                            val reportItem = adapter!!.mItems[i] as ReportItem
                            if (reportItem.Presenter.configName == _config
                                && reportItem.Presenter.reportType.name == _class
                            ) {
                                reportItem.selected = true
                                reportItem.mode = _mode
                                adapter!!.notifyItemChanged(i)
                                break
                            }
                        }
                    }
                }
            }
        }
        val layoutManager = StickyLayoutManager(this, adapter)
        layoutManager.elevateHeaders(true)
        binding.reportsRecyclerView.layoutManager = layoutManager
        binding.reportsRecyclerView.adapter = adapter
    }

    open class CustomReportItem {
        var isHeader = false
    }

    private class ReportGroup(val IsCustom: Boolean) : CustomReportItem(), StickyHeader {
        init {
            isHeader = true
        }
    }

    class ReportItem(
        val Presenter: ReportPresenter,
        var hasLine: Boolean,
        var hasBar: Boolean,
        var hasPie: Boolean
    ) : CustomReportItem() {
        var selected = false
        var mode = 0
    }

    private class ReportItemHolder(
        inflater: LayoutInflater,
        parent: ViewGroup,
        listener: ((Int) -> Unit)
    ) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report, parent, false)) {
        private val mName: TextView = itemView.findViewById(R.id.report_name)
        private val mDescription: TextView = itemView.findViewById(R.id.report_description)
        private val selectionImageView: ImageView = itemView.findViewById(R.id.selection_icon)
        private val viewTypeImageView: ImageView = itemView.findViewById(R.id.report_view_type)
        var ri: ReportItem? = null

        fun bind(reportItem: ReportItem) {
            ri = reportItem
            mName.text = ri!!.Presenter.name
            mDescription.text = ri!!.Presenter.description
            selectionImageView.visibility = if (ri!!.selected) View.VISIBLE else View.GONE
            viewTypeImageView.visibility = if (ri!!.selected) View.VISIBLE else View.GONE
            if (ri!!.selected) {
                viewTypeImageView.setOnClickListener {
                    do {
                        ri!!.mode = (ri!!.mode + 1) % 3
                    } while (ri!!.mode == 0 && !ri!!.hasLine
                        || ri!!.mode == 1 && !ri!!.hasBar
                        || ri!!.mode == 2 && !ri!!.hasPie
                    )
                    refreshViewTypeImage(ri!!.mode)
                }
                refreshViewTypeImage(ri!!.mode)
            } else {
                viewTypeImageView.setOnClickListener(null)
            }
        }

        private fun refreshViewTypeImage(mode: Int) {
            when (mode) {
                0 -> viewTypeImageView.setImageResource(R.drawable.ic_show_chart_black_24dp)
                1 -> viewTypeImageView.setImageResource(R.drawable.ic_equalizer_black_24dp)
                2 -> viewTypeImageView.setImageResource(R.drawable.ic_pie_chart_black_24dp)
            }
        }

        init {
            itemView.setOnClickListener { listener.invoke(bindingAdapterPosition) }
        }
    }

    private inner class ReportGroupHolder(inflater: LayoutInflater, parent: ViewGroup) :
        RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report_group, parent, false)) {
        private val mTitle: TextView = itemView.findViewById(R.id.report_group_title)

        fun bind(isCustomReport: Boolean) {
            mTitle.text = getString(
                if (isCustomReport) R.string.reports_group_custom else R.string.reports_group_standard
            )
        }

    }

    inner class ReportAdapter(reports: List<ReportPresenter>?) :
        RecyclerView.Adapter<RecyclerView.ViewHolder>(), StickyHeaderHandler {
        val mItems: MutableList<CustomReportItem> = ArrayList()

        override fun getItemCount(): Int {
            return mItems.size
        }

        override fun getItemId(position: Int): Long {
            return position.toLong()
        }

        override fun getItemViewType(position: Int): Int {
            val item = mItems[position]
            return if (item.isHeader) 0 else 1
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val item = mItems[position]
            if (item.isHeader) {
                (holder as ReportGroupHolder).bind((item as ReportGroup).IsCustom)
            } else {
                val reportItem = item as ReportItem
                (holder as ReportItemHolder).bind(reportItem)
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val layoutInflater = LayoutInflater.from(this@ReportWidgetConfigureActivity)
            return if (viewType == 0) ReportGroupHolder(
                layoutInflater,
                parent
            ) else ReportItemHolder(
                layoutInflater,
                parent
            ) label@
            { position: Int ->
                var oldPosition = -1
                for (item in mItems) {
                    if (item is ReportItem && item.selected) {
                        oldPosition = mItems.indexOf(item)
                        break
                    }
                }
                if (oldPosition == position) return@label
                if (oldPosition >= 0) {
                    val reportItem = mItems[oldPosition] as ReportItem
                    reportItem.selected = false
                    notifyItemChanged(oldPosition)
                }
                val reportItem = mItems[position] as ReportItem
                reportItem.selected = true
                reportItem.mode = 0
                while (reportItem.mode == 0 && !reportItem.hasLine
                    || reportItem.mode == 1 && !reportItem.hasBar
                    || reportItem.mode == 2 && !reportItem.hasPie
                ) {
                    reportItem.mode = (reportItem.mode + 1) % 3
                }
                notifyItemChanged(position)
            }
        }

        override fun getAdapterData(): List<*> {
            return mItems
        }

        fun setItems(reports: List<ReportPresenter>) {
            mItems.clear()
            //Adding custom reports
            for (presenter in reports) {
                val className =
                    presenter.reportType.name.replace(".ViewModels.", ".widget.renders.")
                        .replace("ViewModel", "Render")
                val clazz: Class<*>? = try {
                    Class.forName(className)
                } catch (e: ClassNotFoundException) {
                    null
                }
                if (!presenter.configName.isNullOrBlank() && clazz != null) {
                    mItems.add(
                        ReportItem(
                            presenter,
                            LineChartRenderInterface::class.java.isAssignableFrom(clazz),
                            BarChartRenderInterface::class.java.isAssignableFrom(clazz),
                            PieChartRenderInterface::class.java.isAssignableFrom(clazz)
                        )
                    )
                }
            }
            //Inserting custom header
            var customReportsCount = mItems.size
            if (customReportsCount > 0) {
                mItems.add(0, ReportGroup(true))
                ++customReportsCount
            }
            val pos = mItems.size
            //Adding standard reports
            for (presenter in reports) {
                val className =
                    presenter.reportType.name.replace(".ViewModels.", ".widget.renders.")
                        .replace("ViewModel", "Render")
                val clazz: Class<*>? = try {
                    Class.forName(className)
                } catch (e: ClassNotFoundException) {
                    null
                }
                if (presenter.configName.isNullOrBlank() && clazz != null) {
                    mItems.add(
                        ReportItem(
                            presenter,
                            LineChartRenderInterface::class.java.isAssignableFrom(clazz),
                            BarChartRenderInterface::class.java.isAssignableFrom(clazz),
                            PieChartRenderInterface::class.java.isAssignableFrom(clazz)
                        )
                    )
                }
            }
            //Adding header for standard reports
            if (mItems.size > customReportsCount) {
                mItems.add(pos, ReportGroup(false))
            }
            notifyDataSetChanged()
        }

        val currentReportItem: ReportItem?
            get() {
                for (item in mItems) {
                    if (item is ReportItem && item.selected) {
                        return item
                    }
                }
                return null
            }

        init {
            reports?.let { setItems(it) }
        }
    }

    companion object {
        fun launchReportUpdater(context: Context, widgetId: Int) {
            val inputData = Data.Builder()
                .putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                .build()
            val workRequest = OneTimeWorkRequest.Builder(ReportUpdateWorker::class.java)
                .addTag(ReportUpdateWorker.JOB_UNIQUE_NAME)
                .setInputData(inputData)
                .build()
            WorkManager.getInstance(context).enqueue(workRequest)
        }
    }
}
