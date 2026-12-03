package com.vinaykpro.chatbuilder.ui.components

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

@Composable
fun ChatNativeAdView(
    adLoader: AdLoader? = null,
    ad: NativeAd?,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val bg = if (isDark) 0xFF20282C.toInt() else 0xFFF5F7F8.toInt()
    val fg = if (isDark) 0xFFF4F7F8.toInt() else 0xFF172126.toInt()
    val secondary = if (isDark) 0xFFBCC8CD.toInt() else 0xFF53636B.toInt()
    val border = if (isDark) 0xFF637178.toInt() else 0xFF8A999F.toInt()
    val badgeBg = if (isDark) 0xFF39474E.toInt() else 0xFFE1E8EC.toInt()
    val accent = if (isDark) 0xFF80CBC4.toInt() else 0xFF00695C.toInt()

    fun Int.dp(): Int =
        (this * context.resources.displayMetrics.density).toInt()

    LaunchedEffect(adLoader) {
        adLoader?.loadAd(AdRequest.Builder().build())
    }

    if (ad != null) {
        AndroidView(
            modifier = modifier,
            factory = {
                NativeAdView(context).apply {
                    val adView = this

                    val card = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(12.dp(), 9.dp(), 12.dp(), 9.dp())
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            setColor(bg)
                            cornerRadius = 10.dp().toFloat()
                            setStroke(1.dp(), border)
                        }
                        layoutParams = ViewGroup.MarginLayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply {
                            marginStart = 12.dp()
                            marginEnd = 12.dp()
                            topMargin = 12.dp()
                            bottomMargin = 12.dp()
                        }
                    }

                    val badge = TextView(context).apply {
                        text = "ADVERTISEMENT"
                        setTextColor(fg)
                        textSize = 10f
                        setTypeface(null, Typeface.BOLD)
                        letterSpacing = 0.05f
                        gravity = android.view.Gravity.CENTER
                        setPadding(7.dp(), 3.dp(), 7.dp(), 3.dp())
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            setColor(badgeBg)
                            cornerRadius = 4.dp().toFloat()
                            setStroke(1.dp(), border)
                        }
                        contentDescription = "Advertisement"
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply {
                            bottomMargin = 8.dp()
                        }
                    }

                    card.addView(badge)

                    val row = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                    }

                    val icon = ImageView(context).apply {
                        id = View.generateViewId()
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        layoutParams = LinearLayout.LayoutParams(
                            48.dp(), 48.dp()
                        ).apply {
                            marginEnd = 8.dp()
                        }
                    }
                    adView.iconView = icon
                    row.addView(icon)

                    val textColumn = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1f
                        )
                    }

                    val headline = TextView(context).apply {
                        id = View.generateViewId()
                        setTextColor(fg)
                        setTypeface(null, Typeface.BOLD)
                        textSize = 13f
                        maxLines = 2
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    }
                    adView.headlineView = headline
                    textColumn.addView(headline)

                    val body = TextView(context).apply {
                        id = View.generateViewId()
                        setTextColor(secondary)
                        textSize = 11f
                        maxLines = 2
                        ellipsize = android.text.TextUtils.TruncateAt.END
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply {
                            topMargin = 3.dp()
                        }
                    }
                    adView.bodyView = body
                    textColumn.addView(body)

                    row.addView(textColumn)

                    val cta = Button(context).apply {
                        id = View.generateViewId()
                        setTextColor(0xFFFFFFFF.toInt())
                        textSize = 11f
                        setTypeface(null, Typeface.BOLD)
                        isAllCaps = false
                        minHeight = 0
                        minimumHeight = 0
                        minWidth = 0
                        minimumWidth = 0
                        setPadding(10.dp(), 4.dp(), 10.dp(), 4.dp())
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            setColor(accent)
                            cornerRadius = 6.dp().toFloat()
                        }
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply {
                            marginStart = 6.dp()
                        }
                    }
                    adView.callToActionView = cta
                    row.addView(cta)

                    card.addView(row)
                    addView(card)
                }
            },
            update = { nativeAdView ->
                nativeAdView.setNativeAd(ad)

                val headline = nativeAdView.headlineView as TextView
                val body = nativeAdView.bodyView as TextView
                val icon = nativeAdView.iconView as ImageView
                val cta = nativeAdView.callToActionView as Button

                headline.text = ad.headline

                if (!ad.body.isNullOrBlank()) {
                    body.text = ad.body
                    body.visibility = View.VISIBLE
                } else {
                    body.visibility = View.GONE
                }

                val drawable = ad.icon?.drawable
                if (drawable != null) {
                    icon.setImageDrawable(drawable)
                    icon.visibility = View.VISIBLE
                } else {
                    icon.setImageDrawable(null)
                    icon.visibility = View.GONE
                }

                if (!ad.callToAction.isNullOrBlank()) {
                    cta.text = ad.callToAction
                    cta.visibility = View.VISIBLE
                } else {
                    cta.visibility = View.GONE
                }
            }
        )
    }
}