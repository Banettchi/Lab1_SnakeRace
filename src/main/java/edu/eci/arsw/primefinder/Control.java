/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package edu.eci.arsw.primefinder;

import java.util.Scanner;

/**
 *
 */
public class Control extends Thread {
    
    private final static int NTHREADS = 3;
    private final static int MAXVALUE = 30000000;
    private final static int TMILISECONDS = 5000;

    private final int NDATA = MAXVALUE / NTHREADS;

    private PrimeFinderThread pft[];
    private PauseController controller;
    
    private Control() {
        super();
        this.pft = new PrimeFinderThread[NTHREADS];
        this.controller = new PauseController();

        int i;
        for(i = 0;i < NTHREADS - 1; i++) {
            PrimeFinderThread elem = new PrimeFinderThread(i*NDATA, (i+1)*NDATA, controller);
            pft[i] = elem;
        }
        pft[i] = new PrimeFinderThread(i*NDATA, MAXVALUE + 1, controller);
    }
    
    public static Control newControl() {
        return new Control();
    }

    @Override
    public void run() {
        for(int i = 0;i < NTHREADS;i++ ) {
            pft[i].start();
        }
        
        Scanner scanner = new Scanner(System.in);
        
        while (true) {
            try {
                Thread.sleep(TMILISECONDS);
                controller.pause();
                
                // Give threads time to pause
                Thread.sleep(200);
                
                int totalPrimes = 0;
                for (int i = 0; i < NTHREADS; i++) {
                    totalPrimes += pft[i].getPrimes().size();
                }
                
                System.out.println("=== PAUSED ===");
                System.out.println("Primes found so far: " + totalPrimes);
                System.out.println("Press ENTER to resume...");
                
                scanner.nextLine();
                
                System.out.println("Resuming...");
                controller.resume();
                
                boolean anyAlive = false;
                for (int i = 0; i < NTHREADS; i++) {
                    if (pft[i].isAlive()) {
                        anyAlive = true;
                        break;
                    }
                }
                if (!anyAlive) {
                    System.out.println("All threads finished.");
                    break;
                }
                
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }
    
}
