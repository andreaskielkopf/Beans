/**
 * 
 */
package de.uhingen.kielkopf.andreas.beans.data;

import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;

/**
 * @author Andreas Kielkopf
 * @param <T1>
 * @param <T2>
 * @param o
 * @param p
 * 
 * @param ts_ns
 *           Timestamp in Nanoekunden
 */
public record DelayedPair<T1, T2>(T1 o, T2 p, long ts_ns) implements Delayed {
   /**
    * @param delay_ms
    *           Delay in ms
    * @param t_
    *           Objekt von Typ T
    */
   public DelayedPair(int delay_ms, T1 o_, T2 p_) {
      this(o_, p_, System.nanoTime() + delay_ms * 1_000_000L);
   }
   @Override
   public int compareTo(Delayed d) {
      return Math.clamp(getDelay(TimeUnit.NANOSECONDS) - d.getDelay(TimeUnit.NANOSECONDS), Integer.MIN_VALUE,
               Integer.MAX_VALUE);
   }
   @Override
   public long getDelay(TimeUnit unit) { // nanosekunden
      return unit.convert(ts_ns - System.nanoTime(), TimeUnit.NANOSECONDS);
   }
}
