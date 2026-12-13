package com.cooobird.datatip.api.node;

import com.cooobird.datatip.api.render.RenderTransform;

import java.util.List;

/// 节点的局部绘制动画。时长与延迟使用秒，位置使用像素，旋转使用角度。
public record TipAnimation(double duration, double delay, Easing easing, Repeat repeat, List<Keyframe> keyframes) {
    public record Keyframe(double at, Pose pose, Easing easing) {
        public Keyframe {
            TipModifiers.requireUnitInterval(at, "keyframe.at");
        }
    }

    public TipAnimation(double duration, double delay, Easing easing, Repeat repeat, Pose from, Pose to) {
        this(duration, delay, easing, repeat, List.of(new Keyframe(0, from, easing), new Keyframe(1, to, easing)));
    }

    public TipAnimation {
        TipModifiers.requirePositiveFinite(duration, "duration");
        TipModifiers.requireFinite(delay, "delay");
        keyframes = List.copyOf(keyframes);
        if (keyframes.size() < 2 || keyframes.get(0).at() != 0 || keyframes.get(keyframes.size() - 1).at() != 1) {
            throw new IllegalArgumentException("Animation keyframes must start at 0 and end at 1");
        }
        for (int i = 1; i < keyframes.size(); i++) {
            if (keyframes.get(i).at() <= keyframes.get(i - 1).at()) {
                throw new IllegalArgumentException("Animation keyframe times must increase");
            }
        }
        if (delay < 0) throw new IllegalArgumentException("Animation delay cannot be negative");
    }

    public enum Repeat {ONCE, LOOP, PING_PONG}

    public enum Easing {
        LINEAR, EASE_IN, EASE_OUT, EASE_IN_OUT;

        double apply(double t) {
            return switch (this) {
                case LINEAR -> t;
                case EASE_IN -> t * t;
                case EASE_OUT -> t * (2 - t);
                case EASE_IN_OUT -> t * t * (3 - 2 * t);
            };
        }
    }

    public record Pose(double offsetX, double offsetY, double scaleX, double scaleY, double rotation, double opacity) {
        public static final Pose IDENTITY = new Pose(0, 0, 1, 1, 0, 1);

        public Pose {
            TipModifiers.requireFinite(offsetX, "offsetX");
            TipModifiers.requireFinite(offsetY, "offsetY");
            TipModifiers.requirePositiveFinite(scaleX, "scaleX");
            TipModifiers.requirePositiveFinite(scaleY, "scaleY");
            TipModifiers.requireFinite(rotation, "rotation");
            TipModifiers.requireUnitInterval(opacity, "opacity");
        }

        public RenderTransform transform(double pivotX, double pivotY) {
            if (scaleX == 1 && scaleY == 1 && rotation == 0) {
                return offsetX == 0 && offsetY == 0 ? RenderTransform.IDENTITY : RenderTransform.translation(offsetX, offsetY);
            }
            return RenderTransform.around(pivotX, pivotY, scaleX, scaleY, rotation, offsetX, offsetY);
        }
    }

    public Pose sample(double seconds) {
        if (seconds <= delay) return keyframes.get(0).pose();
        double elapsed = seconds - delay;
        double phase = switch (repeat) {
            case ONCE -> Math.min(1, elapsed / duration);
            case LOOP -> elapsed % duration / duration;
            case PING_PONG -> 1 - Math.abs(1 - elapsed % (2 * duration) / duration);
        };
        if (phase <= 0) return keyframes.get(0).pose();
        if (phase >= 1) return keyframes.get(keyframes.size() - 1).pose();
        int low = 0;
        int high = keyframes.size() - 1;
        while (high - low > 1) {
            int mid = (low + high) >>> 1;
            if (keyframes.get(mid).at() <= phase) low = mid;
            else high = mid;
        }
        var start = keyframes.get(low);
        var end = keyframes.get(high);
        Pose from = start.pose();
        Pose to = end.pose();
        double t = start.easing().apply((phase - start.at()) / (end.at() - start.at()));
        return new Pose(
            mix(from.offsetX, to.offsetX, t), mix(from.offsetY, to.offsetY, t),
            mix(from.scaleX, to.scaleX, t), mix(from.scaleY, to.scaleY, t),
            mix(from.rotation, to.rotation, t), mix(from.opacity, to.opacity, t));
    }

    private static double mix(double a, double b, double t) {
        return a == b ? a : a * (1 - t) + b * t;
    }
}
