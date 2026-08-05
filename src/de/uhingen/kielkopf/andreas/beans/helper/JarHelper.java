/**
 * 
 */
package de.uhingen.kielkopf.andreas.beans.helper;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Versuche das Erstellungsdatum der JAR-Datei zu erkennen
 * 
 * @author Andreas Kielkopf
 *
 */
public class JarHelper {
   private static Path jarPath;
   /**
    * @return teste ob wir aus Eclipse heraus arbeiten
    */
   public static boolean inEclipse() {
      return !(getJarEntry() instanceof JarEntry);
   }
   /**
    * @return DateTime zu der das Programm in die JAR-Datei verpackt wurde
    */
   public static String getDateTime() {
      return getJarEntry() instanceof final JarEntry j ? getDateTime(j.getTimeLocal(), 16) : "";
   }
   private static String getDateTime(LocalDateTime ldt, int n) {
      return ldt.toString().replace('T', ' ').substring(0, n);
   }
   /**
    * Holt den JAR-Entry für die Manifestdatei
    * 
    * @return
    */
   private static JarEntry getJarEntry() {
      if (getJarPath() instanceof final Path jp && jp.toString() instanceof String s
               && (s.endsWith(".jar") | !s.contains(".")))
         try (JarFile f=new JarFile(jp.toFile())) {
            return f.getJarEntry("META-INF/MANIFEST.MF");
         } catch (NullPointerException | IOException e) {
            System.err.println(e);
         }
      return null;
   }
   /**
    * Versucht den Pfad zur JAR-Datei zu ermitteln
    * 
    * @return
    */
   public static Path getJarPath() {
      if (jarPath == null) {
         final var fhc=FrameHelper.class;
         try {
            jarPath=Paths.get(fhc.getProtectionDomain().getCodeSource().getLocation().toURI());
         } catch (NullPointerException | URISyntaxException e) {
            System.err.println(e);
            if (fhc.getResource('/' + fhc.getName().replace('.', '/') + ".class") instanceof final URL url) {
               final var s=url.toString();
               // System.out.println(url);
               // Beispiel: "jar:file:/path/to/app.jar!/com/example/Main.class" oder "file:/.../classes/com/..."
               if (s.startsWith("jar:"))
                  jarPath=Paths.get(URI.create(s.substring(4).split("!")[0]));
               // else
               // if (s.startsWith("file:")) {
               // läuft aus Klassenverzeichnis (IDE); evtl. Pfad zum Klassenordner verwenden
               // }
            }
         }
      }
      return jarPath;
   }
}
