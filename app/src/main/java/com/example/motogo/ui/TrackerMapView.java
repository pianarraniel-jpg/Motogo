package com.example.motogo.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

import com.example.motogo.model.Booking;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom lightweight city map view for tracking booked motorcycles offline.
 * Supports tracking one booking uniquely (shop hub, route trail, pulsing rider pin)
 * or showing all active riders simultaneously in fleet mode.
 */
public class TrackerMapView extends View {

    public interface OnBookingPinClickListener {
        void onBookingPinClick(Booking booking);
    }

    private static final int[] USER_PIN_COLORS = {
            0xFF248F7F, // MotoGo teal
            0xFF2A5FA8, // Deep blue
            0xFFD97706, // Amber
            0xFF7C3AED, // Purple
            0xFFDC2626  // Coral red
    };

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint parkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint riverPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint minorRoadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint majorRoadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mapLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pulsePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shopPinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint calloutBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint calloutBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint calloutTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinIconTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path clipPath = new Path();
    private final Path riverPath = new Path();
    private final Path trailPath = new Path();
    private final RectF bounds = new RectF();
    private final RectF calloutRect = new RectF();

    private Booking singleBooking;
    private final List<Booking> fleetBookings = new ArrayList<>();
    private final List<PinHitTarget> hitTargets = new ArrayList<>();
    private boolean fleetMode;
    private OnBookingPinClickListener pinClickListener;

    private float pulseFraction;
    private ValueAnimator pulseAnimator;
    private float density;

    private static final class PinHitTarget {
        final Booking booking;
        final float cx;
        final float cy;

        PinHitTarget(Booking booking, float cx, float cy) {
            this.booking = booking;
            this.cx = cx;
            this.cy = cy;
        }
    }

    public TrackerMapView(Context context) {
        super(context);
        init(context);
    }

    public TrackerMapView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public TrackerMapView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        density = context.getResources().getDisplayMetrics().density;

        bgPaint.setColor(0xFFF3F7F6);
        bgPaint.setStyle(Paint.Style.FILL);

        parkPaint.setColor(0xFFDFEFEA);
        parkPaint.setStyle(Paint.Style.FILL);

        riverPaint.setColor(0xFFD6E9F5);
        riverPaint.setStyle(Paint.Style.STROKE);
        riverPaint.setStrokeCap(Paint.Cap.ROUND);
        riverPaint.setStrokeWidth(14f * density);

        minorRoadPaint.setColor(0xFFE5ECEA);
        minorRoadPaint.setStyle(Paint.Style.STROKE);
        minorRoadPaint.setStrokeWidth(3f * density);

        majorRoadPaint.setColor(Color.WHITE);
        majorRoadPaint.setStyle(Paint.Style.STROKE);
        majorRoadPaint.setStrokeCap(Paint.Cap.ROUND);
        majorRoadPaint.setStrokeWidth(7f * density);

        mapLabelPaint.setColor(0xFF8AA19C);
        mapLabelPaint.setTextSize(9.5f * density);
        mapLabelPaint.setFakeBoldText(true);

        trailPaint.setColor(0xFF248F7F);
        trailPaint.setStyle(Paint.Style.STROKE);
        trailPaint.setStrokeWidth(3f * density);
        trailPaint.setStrokeCap(Paint.Cap.ROUND);
        trailPaint.setStrokeJoin(Paint.Join.ROUND);
        trailPaint.setPathEffect(new DashPathEffect(
                new float[]{7f * density, 5f * density}, 0f));

        pulsePaint.setStyle(Paint.Style.FILL);

        pinFillPaint.setStyle(Paint.Style.FILL);

        pinStrokePaint.setColor(Color.WHITE);
        pinStrokePaint.setStyle(Paint.Style.STROKE);
        pinStrokePaint.setStrokeWidth(2.5f * density);

        shopPinPaint.setColor(0xFF1B6F63);
        shopPinPaint.setStyle(Paint.Style.FILL);

        calloutBgPaint.setColor(Color.WHITE);
        calloutBgPaint.setStyle(Paint.Style.FILL);
        calloutBgPaint.setShadowLayer(4f * density, 0f, 2f * density, 0x22000000);

        calloutBorderPaint.setColor(0xFFD5E3DF);
        calloutBorderPaint.setStyle(Paint.Style.STROKE);
        calloutBorderPaint.setStrokeWidth(1f * density);

        calloutTextPaint.setColor(0xFF1B1B1B);
        calloutTextPaint.setTextSize(10.5f * density);
        calloutTextPaint.setFakeBoldText(true);

        pinIconTextPaint.setColor(Color.WHITE);
        pinIconTextPaint.setTextSize(10f * density);
        pinIconTextPaint.setTextAlign(Paint.Align.CENTER);
        pinIconTextPaint.setFakeBoldText(true);

        borderPaint.setColor(0xFFE3E6E5);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1.2f * density);

        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    /** Displays one booking's unique route and live location. */
    public void setBooking(Booking booking) {
        this.fleetMode = false;
        this.singleBooking = booking;
        this.fleetBookings.clear();
        updatePulseState();
        invalidate();
    }

    /** Displays all active riders in the shop fleet simultaneously. */
    public void setFleetBookings(List<Booking> bookings) {
        this.fleetMode = true;
        this.singleBooking = null;
        this.fleetBookings.clear();
        if (bookings != null) {
            this.fleetBookings.addAll(bookings);
        }
        updatePulseState();
        invalidate();
    }

    public void setOnBookingPinClickListener(@Nullable OnBookingPinClickListener listener) {
        this.pinClickListener = listener;
    }

    private boolean hasActiveRider() {
        if (!fleetMode) {
            return singleBooking != null && singleBooking.isWithRider();
        }
        for (Booking booking : fleetBookings) {
            if (booking.isWithRider()) {
                return true;
            }
        }
        return false;
    }

    private void updatePulseState() {
        if (hasActiveRider() && isAttachedToWindow()) {
            startPulse();
        } else {
            stopPulse();
        }
    }

    private void startPulse() {
        if (pulseAnimator != null && pulseAnimator.isRunning()) {
            return;
        }
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f);
        pulseAnimator.setDuration(1700);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setInterpolator(new LinearInterpolator());
        pulseAnimator.addUpdateListener(anim -> {
            pulseFraction = (float) anim.getAnimatedValue();
            invalidate();
        });
        pulseAnimator.start();
    }

    private void stopPulse() {
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            pulseAnimator = null;
        }
        pulseFraction = 0f;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updatePulseState();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopPulse();
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP && pinClickListener != null
                && !hitTargets.isEmpty()) {
            float tx = event.getX();
            float ty = event.getY();
            float hitRadius = 28f * density;
            for (PinHitTarget target : hitTargets) {
                float dx = tx - target.cx;
                float dy = ty - target.cy;
                if (dx * dx + dy * dy <= hitRadius * hitRadius) {
                    pinClickListener.onBookingPinClick(target.booking);
                    performClick();
                    return true;
                }
            }
        }
        return super.onTouchEvent(event) || (pinClickListener != null && !hitTargets.isEmpty());
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        float radius = 16f * density;
        bounds.set(1f * density, 1f * density, w - 1f * density, h - 1f * density);
        clipPath.reset();
        clipPath.addRoundRect(bounds, radius, radius, Path.Direction.CW);

        canvas.save();
        canvas.clipPath(clipPath);

        drawCityBaseMap(canvas, w, h);

        hitTargets.clear();
        if (fleetMode) {
            drawFleetOverlay(canvas, w, h);
        } else if (singleBooking != null) {
            drawSingleBookingOverlay(canvas, w, h, singleBooking);
        }

        canvas.restore();
        canvas.drawRoundRect(bounds, radius, radius, borderPaint);
    }

    private void drawCityBaseMap(Canvas canvas, float w, float h) {
        // Background
        canvas.drawRect(0, 0, w, h, bgPaint);

        // Parks / green zones
        canvas.drawRoundRect(new RectF(w * 0.06f, h * 0.10f, w * 0.28f, h * 0.30f),
                12f * density, 12f * density, parkPaint);
        canvas.drawRoundRect(new RectF(w * 0.66f, h * 0.56f, w * 0.92f, h * 0.84f),
                14f * density, 14f * density, parkPaint);

        // Subtle river curve
        riverPath.reset();
        riverPath.moveTo(-10f, h * 0.82f);
        riverPath.cubicTo(w * 0.30f, h * 0.72f, w * 0.52f, h * 0.92f, w + 10f, h * 0.76f);
        canvas.drawPath(riverPath, riverPaint);

        // Secondary street grid
        for (int i = 1; i <= 5; i++) {
            float x = w * (i / 6f);
            canvas.drawLine(x, 0, x, h, minorRoadPaint);
        }
        for (int i = 1; i <= 3; i++) {
            float y = h * (i / 4f);
            canvas.drawLine(0, y, w, y, minorRoadPaint);
        }

        // Major arterial avenues
        canvas.drawLine(0, h * 0.48f, w, h * 0.38f, majorRoadPaint);
        canvas.drawLine(w * 0.24f, 0, w * 0.42f, h, majorRoadPaint);
        canvas.drawLine(w * 0.70f, 0, w * 0.60f, h, majorRoadPaint);
        canvas.drawLine(0, h * 0.68f, w, h * 0.62f, majorRoadPaint);

        // District labels
        canvas.drawText("CENTRO", w * 0.08f, h * 0.22f, mapLabelPaint);
        canvas.drawText("MAGSAYSAY", w * 0.47f, h * 0.18f, mapLabelPaint);
        canvas.drawText("DIVERSION RD", w * 0.66f, h * 0.88f, mapLabelPaint);
    }

    private void drawSingleBookingOverlay(Canvas canvas, float w, float h, Booking booking) {
        Booking.LocationPoint shop = booking.getShopHub();
        float sx = toScreenX(shop.mapX, w);
        float sy = toScreenY(shop.mapY, h);

        if (booking.isWithRider()) {
            List<Booking.LocationPoint> trail = booking.getTrailPoints();
            if (trail.size() >= 2) {
                trailPath.reset();
                trailPath.moveTo(toScreenX(trail.get(0).mapX, w), toScreenY(trail.get(0).mapY, h));
                for (int i = 1; i < trail.size(); i++) {
                    trailPath.lineTo(toScreenX(trail.get(i).mapX, w),
                            toScreenY(trail.get(i).mapY, h));
                }
                trailPaint.setColor(0xFF248F7F);
                canvas.drawPath(trailPath, trailPaint);
            }

            // Draw shop hub marker
            drawShopPin(canvas, sx, sy, w, "Shop Hub");

            // Draw live pulsing rider pin
            Booking.LocationPoint current = booking.getCurrentLocation();
            float rx = toScreenX(current.mapX, w);
            float ry = toScreenY(current.mapY, h);
            int color = colorForBooking(booking);
            drawPulsingRiderPin(canvas, rx, ry, color, initials(booking.getRiderName()));
            drawCallout(canvas, rx, ry - 18f * density, w,
                    booking.getRiderName() + " \u2022 " + booking.getMotorcycleName());
            hitTargets.add(new PinHitTarget(booking, rx, ry));
        } else {
            // Parked at shop
            drawShopPin(canvas, sx, sy, w, null);
            drawCallout(canvas, sx, sy - 18f * density, w,
                    "Parked at " + booking.getShopName());
        }
    }

    private void drawFleetOverlay(Canvas canvas, float w, float h) {
        // Draw main shop hub reference marker
        float hubX = toScreenX(0.20f, w);
        float hubY = toScreenY(0.52f, h);
        drawShopPin(canvas, hubX, hubY, w, "Shop Hub");

        int activeCount = 0;
        for (int i = 0; i < fleetBookings.size(); i++) {
            Booking booking = fleetBookings.get(i);
            if (!booking.isWithRider()) {
                continue;
            }
            activeCount++;
            Booking.LocationPoint shop = booking.getShopHub();
            Booking.LocationPoint current = booking.getCurrentLocation();
            float sx = toScreenX(shop.mapX, w);
            float sy = toScreenY(shop.mapY, h);
            float rx = toScreenX(current.mapX, w);
            float ry = toScreenY(current.mapY, h);

            int color = colorForBooking(booking);
            trailPaint.setColor(color);
            trailPath.reset();
            trailPath.moveTo(sx, sy);
            trailPath.lineTo(rx, ry);
            canvas.drawPath(trailPath, trailPaint);

            drawPulsingRiderPin(canvas, rx, ry, color, initials(booking.getRiderName()));
            String shortTag = firstName(booking.getRiderName()) + " \u2022 "
                    + booking.getRiderId();
            drawCallout(canvas, rx, ry - 17f * density, w, shortTag);
            hitTargets.add(new PinHitTarget(booking, rx, ry));
        }

        if (activeCount == 0) {
            drawCallout(canvas, w * 0.56f, h * 0.50f, w,
                    "All booked motors are currently at the shop");
        }
    }

    private void drawShopPin(Canvas canvas, float cx, float cy, float w, @Nullable String label) {
        float r = 10f * density;
        canvas.drawCircle(cx, cy, r, shopPinPaint);
        canvas.drawCircle(cx, cy, r, pinStrokePaint);
        Paint.FontMetrics fm = pinIconTextPaint.getFontMetrics();
        float textY = cy - (fm.ascent + fm.descent) / 2f;
        canvas.drawText("S", cx, textY, pinIconTextPaint);

        if (label != null) {
            drawCallout(canvas, cx, cy + 22f * density, w, label);
        }
    }

    private void drawPulsingRiderPin(Canvas canvas, float cx, float cy, int color, String badge) {
        float maxRadius = 26f * density;
        float minRadius = 11f * density;
        float currentRadius = minRadius + (maxRadius - minRadius) * pulseFraction;
        int alpha = (int) (110 * (1f - pulseFraction));
        pulsePaint.setColor((color & 0x00FFFFFF) | (alpha << 24));
        canvas.drawCircle(cx, cy, currentRadius, pulsePaint);

        float pinRadius = 12f * density;
        pinFillPaint.setColor(color);
        canvas.drawCircle(cx, cy, pinRadius, pinFillPaint);
        canvas.drawCircle(cx, cy, pinRadius, pinStrokePaint);

        Paint.FontMetrics fm = pinIconTextPaint.getFontMetrics();
        float textY = cy - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(badge, cx, textY, pinIconTextPaint);
    }

    private void drawCallout(Canvas canvas, float anchorX, float anchorY, float viewWidth,
                             String text) {
        float padH = 9f * density;
        float padV = 5f * density;
        float textWidth = calloutTextPaint.measureText(text);
        float boxWidth = textWidth + padH * 2f;
        Paint.FontMetrics fm = calloutTextPaint.getFontMetrics();
        float textHeight = fm.descent - fm.ascent;
        float boxHeight = textHeight + padV * 2f;

        float margin = 8f * density;
        float left = anchorX - boxWidth / 2f;
        if (left < margin) {
            left = margin;
        } else if (left + boxWidth > viewWidth - margin) {
            left = viewWidth - margin - boxWidth;
        }

        float top = anchorY - boxHeight / 2f;
        if (top < margin) {
            top = margin;
        }
        float bottom = top + boxHeight;
        if (bottom > getHeight() - margin) {
            bottom = getHeight() - margin;
            top = bottom - boxHeight;
        }

        calloutRect.set(left, top, left + boxWidth, bottom);
        float corner = boxHeight / 2f;
        canvas.drawRoundRect(calloutRect, corner, corner, calloutBgPaint);
        canvas.drawRoundRect(calloutRect, corner, corner, calloutBorderPaint);
        canvas.drawText(text, left + padH, top + padV - fm.ascent, calloutTextPaint);
    }

    private float toScreenX(float normX, float w) {
        float pad = 26f * density;
        return pad + normX * (w - pad * 2f);
    }

    private float toScreenY(float normY, float h) {
        float pad = 28f * density;
        return pad + normY * (h - pad * 2f);
    }

    private static int colorForBooking(Booking booking) {
        int idx = Math.abs(booking.getRiderId().hashCode()) % USER_PIN_COLORS.length;
        return USER_PIN_COLORS[idx];
    }

    private static String initials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "R";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
    }

    private static String firstName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "Rider";
        }
        String[] parts = name.trim().split("\\s+");
        return parts[0];
    }
}
