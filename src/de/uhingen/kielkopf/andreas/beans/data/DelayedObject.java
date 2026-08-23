/**
 * 
 */
package de.uhingen.kielkopf.andreas.beans.data;

import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;

/**
 * @author Andreas Kielkopf
 * @param <U>
 *           Objekttyp
 * @param t
 *           Objekt von Typ T
 * @param ts_ns
 *           Timestamp in Nanoekunden
 */
public record DelayedObject<U>(U t, long ts_ns) implements Delayed {
   /**
    * @param delay_ms
    *           Delay in ms
    * @param t_
    *           Objekt von Typ T
    */
   public DelayedObject(int delay_ms, U t_) {
      this(t_, System.nanoTime() + delay_ms * 1_000_000L);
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
