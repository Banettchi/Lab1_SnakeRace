# **Laboratory One Synchronization and Concurrency**

Colombian School of Engineering Julio Garavito
Software Architectures

---

## **What this laboratory contains**

This laboratory has two parts. The first one works with a program that searches for prime numbers using multiple threads. The second one works with a snake game where each snake is controlled by its own thread. In both cases the starting code had concurrency errors that had to be identified and fixed.

---

## **Project Structure and modified classes**

The project is unified into a single folder. Inside the source folder there are two main packages. The package edu.eci.arsw.primefinder contains all the code for the prime number searcher. The package co.eci.snake contains all the code for the concurrent snake game. Both parts share the same configuration file and can be executed independently.

For the snake game the internal folder architecture is the following.

```text
co.eci.snake
├─ app/                 # Application bootstrap Main
├─ core/                # Domain Board Snake Direction Position
├─ core/engine/         # GameClock ticks Pause Resume
├─ concurrency/         # SnakeRunner per snake logic with virtual threads
└─ ui/legacy/           # Legacy style UI Swing with grid and Action button
```

- **Classes created:** The PauseController class was created. This class is the core of the solution because it acts as a traffic light that stops all threads cleanly using the wait method.
- **Classes modified:**
  - **PrimeFinderThread:** Modified to use the pause controller in each cycle.
  - **Control:** Modified to fix access to the results list using synchronized blocks.
  - **Snake:** Synchronized blocks were added to methods that touch the snake body to fix the problem of several threads modifying it at the same time. Also information on whether it is alive or dead was added using volatile variables.
  - **Board:** A synchronized block was added to the method that moves the snakes so two snakes do not try to use the same cell at the same time. Also the logic to detect crashes between snakes was added.
  - **SnakeApp:** The normal snake list was changed to a safe copy on write array list to prevent the program from crashing when drawing the screen. Graphical statistics when pausing were also added.
  - **SnakeRunner:** The pause controller atomic death counter and logic to stop the thread when the snake dies were added.

---

## **Part One Prime number searcher**

### **What was requested**

The program launched several threads that searched for prime numbers without stopping. The laboratory requested that the program could be paused every certain amount of time to show how many primes had been found up to that moment and then resumed when the user pressed the enter key.

### **Problem found active waiting**

The wrong way to solve this is to make each thread check in an empty cycle if it should pause or not. This is called active waiting and it is a mistake because the thread keeps using the processor without doing any useful work which wastes resources.

### **How it was fixed**

The class PauseController was created to work as a shared checkpoint for all threads. When the program needs to pause each thread reaches that checkpoint and blocks itself using the wait method leaving it completely inactive without consuming processor. The lock used is the PauseController object itself. The condition to pause is an internal boolean variable. By checking this condition inside a loop the lost wakeups problem is avoided because if a thread wakes up by accident it will go back to sleep if the condition is still active. When the user presses enter the main thread calls the notifyAll method inside the same checkpoint which wakes up all threads at once and allows them to continue searching for primes from where they left off.

### **Problem found simultaneous access to result lists**

Each thread saved the found primes in its own list. However the main thread read those same lists to show the results. The problem is that a thread could be writing to the list at the same time the main thread was reading it which could cause incorrect results.

### **How it was fixed**

The word synchronized was used to ensure that reading the lists only happens when no thread is writing to them. Furthermore the statistics are always read after all threads are paused so there is no risk of writing at the same time.

---

## **Part Two Concurrent snake game**

### **What was requested**

The game used one thread per snake. The code had several concurrency problems that caused unpredictable behaviors like snakes drawn incorrectly collisions not detected and a pause button that did not really stop the game logic.

### **Problem found simultaneous access to snake bodies**

The body of each snake is a queue of positions. The thread of that snake modified it while the graphical interface thread and the threads of other snakes read it at the same time. This caused concurrent modification errors and inconsistent positions during drawing.

### **How it was fixed**

All methods of the Snake class that read or modify the snake body were marked with the synchronized word. This guarantees that only one thread at a time can access that information eliminating the problem completely.

### **Problem found unprotected shared snake list**

The list containing all the snakes in the game was a standard array list which is not designed to be used by several threads at the same time. The graphical interface thread iterated over it to draw while other threads could modify it which could cause errors.

### **How it was fixed**

The standard list was replaced by a copy on write array list. This collection is designed for multi thread environments and allows many threads to read at the same time without blocking each other while writes are done safely.

### **Problem found board unprotected against simultaneous access**

The method that moves a snake on the board checked the destination cell and updated it. If two snakes ran simultaneously and both checked the same cell at the same time both could believe the cell was free or had a mouse causing both to eat it when only one should have done so.

### **How it was fixed**

That method was marked with synchronized on the board object. Thus when a thread is processing the movement of a snake all others must wait their turn. The protected region is as small as possible and never includes long pauses so the waiting time for other threads is minimal.

### **Problem found snakes did not die when colliding**

The original code had no logic to detect if the head of one snake hit the body of another. The snakes simply passed through each other without consequences.

### **How it was fixed**

The board movement method was modified so that besides checking the destination cell it compares the new head position against the body positions of all other snakes. If there is a crash the snake dies. The order in which snakes die is kept with an atomic integer counter which guarantees the number is assigned correctly even if several threads die at the same time.

### **Problem found pause did not stop game logic**

The original pause button only stopped the visual refresh clock. The snake threads kept running in the background moving and crashing even if the user believed the game was paused.

### **How it was fixed**

The PauseController from the first part was reused. Each snake thread checks that checkpoint at the beginning of each cycle. When the user pauses the game all threads get blocked with the wait method without consuming processor. Upon resuming the notifyAll method wakes them all up at the same time. During pause the graphical interface stays active and shows a layer with statistics indicating the longest alive snake and the first one to die. Dead snakes are drawn in gray to differentiate them.

---

## **Game rules and snake information**

The game allows multiple snakes to play at the same time. The snake number zero is colored green and is controlled by the user using the keyboard arrows. If there is more than one snake the snake number one can be controlled using the letters W A S D. All other snakes are controlled automatically by the computer and choose their path randomly.

When the game is paused the screen shows important information about the game state. It calculates the longest alive snake by checking all snakes that are still alive and comparing their lengths to find the one with the highest number. It calculates the first snake to die by checking all dead snakes and finding the one with the lowest death order number which was assigned by the atomic counter when it crashed. Dead snakes are painted in gray color so you can easily tell them apart from the living ones.

---

## **Explanation of special variables and collections**

Besides using synchronized blocks some Java tools ready for multi thread environments were used.

1. **Atomic Variables**
   An atomic integer was used to keep track of the death order of the snakes. If we used a normal number and two snakes died at the exact same time both threads would try to add one to the counter simultaneously. This would cause both to receive the same order number and corrupt the count. The atomic integer ensures the addition operation is indivisible. If two threads try at once the processor automatically organizes them so one goes after the other. This way each snake gets a unique number.

2. **Safe Collections**
   This special list was used to store the snakes. If we used a normal list while the screen is reading the list to draw another thread could try to modify it causing the program to crash. The copy on write array list solves this by allowing many threads to read the list at the same time without problems and if someone needs to write the list creates a quick internal copy so as not to interrupt those who are reading.

3. **Volatile Variables**
   Inside each snake data like whether it is alive or what direction it is heading have the volatile word. Normally each thread keeps a quick copy of variables in the processor internal memory to work faster. The problem is if a thread changes that copy the others do not find out. By using volatile the thread is forced to always read and write in the computer main memory ensuring that if a thread marks the snake as dead all others notice instantly.

---
