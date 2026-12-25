package sheep.api.core;

import sheep.loader.api.LoaderContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Main-thread task queue with frame-based delayed/repeating tasks. */
public final class Scheduler {
    private final LoaderContext context;
    private final ConcurrentLinkedQueue<Runnable> mainTasks = new ConcurrentLinkedQueue<Runnable>();
    private final List<TimedTask> timed = new ArrayList<TimedTask>();
    private long frame;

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

    /** Runs a task after {@code delayFrames} main-thread frames. */
    public Cancellable runLater(long delayFrames, Runnable task) {
        if (task == null) {
            throw new NullPointerException("task");
        }
        TimedTask t = new TimedTask(frame + Math.max(0, delayFrames), 0, task);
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
        TimedTask t = new TimedTask(frame + Math.max(0, initialDelayFrames), intervalFrames, task);
        synchronized (timed) {
            timed.add(t);
        }
        return t;
    }

    /** Called once per frame on the main thread by the sheep-api Mixins. */
    void tick() {
        frame++;
        Runnable r;
        while ((r = mainTasks.poll()) != null) {
            safeRun(r);
        }
        List<TimedTask> due = null;
        synchronized (timed) {
            Iterator<TimedTask> it = timed.iterator();
            while (it.hasNext()) {
                TimedTask t = it.next();
                if (!t.cancelled && t.nextFrame <= frame) {
                    if (due == null) {
                        due = new ArrayList<TimedTask>();
                    }
                    due.add(t);
                    if (t.interval > 0) {
                        t.nextFrame = frame + t.interval;
                    } else {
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

    public long frame() {
        return frame;
    }

    public interface Cancellable {
        void cancel();
    }

    private final class TimedTask implements Cancellable {
        long nextFrame;
        final long interval;
        final Runnable task;
        volatile boolean cancelled;

        TimedTask(long nextFrame, long interval, Runnable task) {
            this.nextFrame = nextFrame;
            this.interval = interval;
            this.task = task;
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
