package app.lawnchair.smartspace

import android.content.Context
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import app.lawnchair.LawnchairLauncher
import app.lawnchair.launcher
import app.lawnchair.ui.preferences.PreferenceActivity
import app.lawnchair.ui.preferences.navigation.Smartspace
import com.android.launcher3.CheckLongPressHelper
import com.android.launcher3.InvariantDeviceProfile
import com.android.launcher3.R
import com.android.launcher3.logging.StatsLogManager
import com.android.launcher3.views.OptionsPopupView

class SmartspaceViewContainer @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    private val previewMode: Boolean = false,
) : FrameLayout(context, attrs) {

    private val longPressHelper = CheckLongPressHelper(this) { performLongClick() }
    private val smartspaceView: View
    private val companionView: app.lawnchair.mochi.widget.MochiCompanionView?
    private val baseRightPadding: Int
    private val companionReservePx: Int
    private val mochiPrefListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "mochi_companion_enabled") {
            post { updateCompanionVisibility() }
        }
    }

    init {
        val inflater = LayoutInflater.from(context)
        smartspaceView = inflater.inflate(R.layout.smartspace_enhanced, this, false) as BcSmartspaceView
        smartspaceView.previewMode = previewMode
        val dp = InvariantDeviceProfile.INSTANCE.get(context).getDeviceProfile(context)
        val leftPadding = dp.widgetPadding.left
        baseRightPadding = dp.widgetPadding.right
        val density = resources.displayMetrics.density
        val companionSizePx = (44f * density).toInt()
        companionReservePx = companionSizePx + (8f * density).toInt()
        smartspaceView.setPadding(leftPadding, top, baseRightPadding, bottom)
        setOnLongClickListener {
            openOptions()
            true
        }
        addView(smartspaceView)

        if (!previewMode) {
            companionView = app.lawnchair.mochi.widget.MochiCompanionView(context).apply {
                contentDescription = context.getString(R.string.mochi_widget_label)
                layoutParams = LayoutParams(
                    companionSizePx,
                    companionSizePx,
                    android.view.Gravity.END or android.view.Gravity.CENTER_VERTICAL,
                ).apply {
                    marginEnd = baseRightPadding
                }
            }
            addView(companionView)
            updateCompanionVisibility()
        } else {
            companionView = null
        }
    }

    private fun updateCompanionVisibility() {
        val view = companionView ?: return
        val enabled = app.lawnchair.mochi.MochiPreferences.getInstance(context).companionEnabled.value
        view.visibility = if (enabled) VISIBLE else GONE
        val rightPad = if (enabled) baseRightPadding + companionReservePx else baseRightPadding
        smartspaceView.setPadding(smartspaceView.paddingLeft, smartspaceView.paddingTop, rightPad, smartspaceView.paddingBottom)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (companionView != null) {
            app.lawnchair.mochi.MochiPreferences.getInstance(context).registerListener(mochiPrefListener)
            updateCompanionVisibility()
        }
    }

    override fun onDetachedFromWindow() {
        if (companionView != null) {
            app.lawnchair.mochi.MochiPreferences.getInstance(context).unregisterListener(mochiPrefListener)
        }
        super.onDetachedFromWindow()
    }

    private fun openOptions() {
        if (previewMode) return

        val launcher = context.launcher
        val pos = Rect()
        launcher.dragLayer.getDescendantRectRelativeToSelf(smartspaceView, pos)
        OptionsPopupView.show<LawnchairLauncher>(launcher, RectF(pos), listOf(getCustomizeOption()), true)
    }

    private fun getCustomizeOption() = OptionsPopupView.OptionItem(
        context,
        R.string.action_customize,
        R.drawable.ic_setting,
        StatsLogManager.LauncherEvent.IGNORE,
    ) {
        context.startActivity(PreferenceActivity.createIntent(context, Smartspace))
        true
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        longPressHelper.onTouchEvent(ev)
        return longPressHelper.hasPerformedLongPress()
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        longPressHelper.onTouchEvent(ev)
        return true
    }

    override fun cancelLongPress() {
        super.cancelLongPress()
        longPressHelper.cancelLongPress()
    }
}
