package sheep.api.core;

import sheep.loader.api.LoaderContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicLong;

/** Main-thread task queue with frame-based and real-time delayed/repeating tasks. */
public final class Scheduler {
    private final LoaderContext context;
    private final AtomicLong frame = new AtomicLong();
    private double elapsedSeconds;
    private final List<TimedTask> timed = new ArrayList<TimedTask>();

    Scheduler(LoaderContext context) {
        this.context = context;
    }

    public void runOnMainThread(Runnable task) {
        if (task == null) {
            throw new NullPointerException("task");
        }
        context.runOnMainThread(task);
    }

    public void runNow(Runnable task) {
        runOnMainThread(task);
    }

    /**
     * Runs a task on the main thread and returns a future for its result.
     * When already on the main thread the task runs immediately.
     */
    public <T> java.util.concurrent.Future<T> submit(Callable<T> task) {
        if (task == null) {
            throw new NullPointerException("task");
        }
        if (context.isMainThread()) {
            FutureTask<T> immediate = new FutureTask<T>(task);
            immediate.run();
            return immediate;
        }
        FutureTask<T> future = new FutureTask<T>(task);
        context.runOnMainThread(future);
        return future;
    }

    /** Alias for {@link #submit(Callable)}: schedules work on the main thread. */
    public <T> java.util.concurrent.Future<T> callOnMainThread(Callable<T> task) {
        return submit(task);
    }

    /** Runs a task after {@code delayFrames} main-thread frames. */
    public Cancellable runLater(long delayFrames, Runnable task) {
        if (task == null) {
            throw new NullPointerException("task");
        }
        TimedTask t = new TimedTask(false, frame.get() + Math.max(0, delayFrames), 0d, 0L, 0d, task);
        synchronized (timed) {
            timed.add(t);
        }
        return t;
    }

    /** Runs a task every {@code intervalFrames} frames after the first delay. */
    public Cancellable repeat(long initialDelayFrames, long intervalFrames, Runnable task) {
        if (task == null) {
            throw new NullPointerException("task");
        }
        if (intervalFrames <= 0) {
            throw new IllegalArgumentException("intervalFrames must be > 0");
        }
        TimedTask t = new TimedTask(false, frame.get() + Math.max(0, initialDelayFrames), 0d, intervalFrames, 0d, task);
        synchronized (timed) {
            timed.add(t);
        }
        return t;
    }

    /** Runs a task after {@code delaySeconds} seconds of game render time. */
    public Cancellable runLaterSeconds(double delaySeconds, Runnable task) {
        if (task == null) {
            throw new NullPointerException("task");
        }
        double due;
        synchronized (timed) {
            due = elapsedSeconds + Math.max(0d, delaySeconds);
        }
        TimedTask t = new TimedTask(true, 0L, due, 0L, 0d, task);
        synchronized (timed) {
            timed.add(t);
        }
        return t;
    }

    /** Runs a task every {@code intervalSeconds} seconds after the first delay. */
    public Cancellable repeatSeconds(double initialDelaySeconds, double intervalSeconds, Runnable task) {
        if (task == null) {
            throw new NullPointerException("task");
        }
        if (intervalSeconds <= 0d) {
            throw new IllegalArgumentException("intervalSeconds must be > 0");
        }
        double due;
        synchronized (timed) {
            due = elapsedSeconds + Math.max(0d, initialDelaySeconds);
        }
        TimedTask t = new TimedTask(true, 0L, due, 0L, intervalSeconds, task);
        synchronized (timed) {
            timed.add(t);
        }
        return t;
    }

    /** Called once per frame on the main thread by the sheep-api Mixins. */
    void tick() {
        tick(0d);
    }

    /** Called once per frame on the main thread with the render delta in seconds. */
    void tick(double deltaSeconds) {
        long currentFrame = frame.incrementAndGet();
        if (deltaSeconds > 0d && !Double.isNaN(deltaSeconds)) {
            elapsedSeconds += Math.min(deltaSeconds, 1d);
        }
        double now = elapsedSeconds;
        List<TimedTask> due = null;
        synchronized (timed) {
            Iterator<TimedTask> it = timed.iterator();
            while (it.hasNext()) {
                TimedTask t = it.next();
                if (!t.cancelled && t.isDue(currentFrame, now)) {
                    if (due == null) {
                        due = new ArrayList<TimedTask>();
                    }
                    due.add(t);
                    if (!t.reschedule(currentFrame, now)) {
                        it.remove();
                    }
                }
            }
        }
        if (due != null) {
            for (TimedTask t : due) {
                if (!t.cancelled) {
                    safeRun(t.task);
                }
            }
        }
    }

    private void safeRun(Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            context.logger().error("Scheduled task failed: " + t, t);
        }
    }

    /** Cancels every pending task (called on game shutdown). */
    public void clear() {
        synchronized (timed) {
            for (TimedTask t : timed) {
                t.cancelled = true;
            }
            timed.clear();
        }
    }

    public long frame() {
        return frame.get();
    }

    public interface Cancellable {
        void cancel();
    }

    private final class TimedTask implements Cancellable {
        final boolean timeBased;
        long nextFrame;
        double nextSeconds;
        final long intervalFrames;
        final double intervalSeconds;
        final Runnable task;
        volatile boolean cancelled;

        TimedTask(boolean timeBased, long nextFrame, double nextSeconds,
                  long intervalFrames, double intervalSeconds, Runnable task) {
            this.timeBased = timeBased;
            this.nextFrame = nextFrame;
            this.nextSeconds = nextSeconds;
            this.intervalFrames = intervalFrames;
            this.intervalSeconds = intervalSeconds;
            this.task = task;
        }

        boolean isDue(long currentFrame, double nowSeconds) {
            return timeBased ? nextSeconds <= nowSeconds : nextFrame <= currentFrame;
        }

        boolean reschedule(long currentFrame, double nowSeconds) {
            if (timeBased) {
                if (intervalSeconds > 0d) {
                    nextSeconds = nowSeconds + intervalSeconds;
                    return true;
                }
                return false;
            }
            if (intervalFrames > 0L) {
                nextFrame = currentFrame + intervalFrames;
                return true;
            }
            return false;
        }

        @Override
        public void cancel() {
            cancelled = true;
            synchronized (timed) {
                timed.remove(this);
            }
        }
    }
}
