package edu.eci.arsw.primefinder;

public class PauseController {
    private boolean paused = false;

    public synchronized void checkPause() throws InterruptedException {
        while (paused) {
            wait();
        }
    }

    public synchronized void pause() {
        paused = true;
    }

    public synchronized void resume() {
        paused = false;
        notifyAll();
    }
    
    public synchronized boolean isPaused() {
        return paused;
    }
}
