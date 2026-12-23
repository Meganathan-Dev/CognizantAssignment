package com.rabo.api.common;

public class ThreadLifecycleDemo {
    private static final Object LOCK = new Object();
    private static boolean workerEnteredWait = false;
    private static boolean releaseWorkerWait = false;

    public static void main(String[] args) throws InterruptedException {
        Thread worker = new Thread(() -> {
            // 1. TIMED_WAITING: sleep for a short duration
            try {
                Thread.sleep(150);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            // 2. WAITING: acquire LOCK, signal main, then wait indefinitely until signaled
            synchronized (LOCK) {
                workerEnteredWait = true;
                LOCK.notifyAll();

                while (!releaseWorkerWait) {
                    try {
                        LOCK.wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }

            // 3. BLOCKED: after being woken, worker must re-acquire LOCK while main holds it
            synchronized (LOCK) {
                // Re-acquired LOCK; about to finish and enter TERMINATED
            }
        }, "WorkerThread");

        // NEW: created, start() not called yet
        System.out.println("1. State: " + worker.getState());

        // RUNNABLE: started and eligible/running
        worker.start();
        System.out.println("2. State: " + worker.getState());

        // TIMED_WAITING: sampled while worker is sleeping
        Thread.sleep(50);
        System.out.println("3. State: " + worker.getState());

        // WAITING: wait until worker enters Object.wait()
        synchronized (LOCK) {
            while (!workerEnteredWait) {
                LOCK.wait();
            }
        }
        System.out.println("4. State: " + worker.getState());

        // BLOCKED: main holds LOCK, wakes worker, and checks state before releasing LOCK
        synchronized (LOCK) {
            releaseWorkerWait = true;
            LOCK.notifyAll();

            // Give worker a brief moment to wake up and attempt re-entering synchronized(LOCK)
            Thread.sleep(50);
            System.out.println("5. State: " + worker.getState());
        }

        // TERMINATED: wait for worker to finish execution
        worker.join();
        System.out.println("6. State: " + worker.getState());
    }
}