/**
 *
 */
package de.uhingen.kielkopf.andreas.beans;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.BevelBorder;
import javax.swing.border.EmptyBorder;

import org.eclipse.jdt.annotation.NonNull;
import org.eclipse.jdt.annotation.Nullable;

/**
 * @author andreas
 *
 */
public class Fontauswahl extends JPanel implements PropertyChangeListener {
   static private final long                                   serialVersionUID=-1221877930226284285L;
   static private final String                                 TAG_FONTFAMILY  ="FONTFAMILY";
   static private final String                                 TAG_FONTSTRECH  ="FONTSTRECH";
   static private final String                                 TAG_FONTSIZE    ="FONTSIZE";
   static private final String                                 TAG_FONTSTYLE   ="FONTSTYLE";
   private JComboBox<String>                                   comboBoxFamily;
   private JSpinner                                            spinnerSize;
   private JComboBox<STYLE>                                    comboBoxStyle;
   private @NonNull String                                     fontFamily      ="DejaVu Sans";
   private float                                               fontSize        =18;
   private STYLE                                               fontStyle       =STYLE.Normal;
   private Font                                                fontFont;
   private JLabel                                              Mustertext;
   private JLabel                                              lblFamily;
   private JLabel                                              lblSize;
   private JLabel                                              lblStyle;
   private JPanel                                              panel;
   private Preferences                                         preferences;
   final private transient CopyOnWriteArraySet<ActionListener> actionListeners =new CopyOnWriteArraySet<>();
   private IntegerView                                         integerStretch;
   private JLabel                                              lblNewLabel;
   final private String                                        pName;
   /**
    * Create the panel.
    */
   public Fontauswahl() {
      this(null);
   }
   /**
    * @param p_name_
    *           für die preferences
    */
   public Fontauswahl(@Nullable String p_name_) {
      pName=p_name_;
      initGUI();
   }
   @SuppressWarnings("javadoc")
   public enum STYLE {
      Normal(Font.PLAIN), Fett(Font.BOLD), Kursiv(Font.ITALIC), FettKursiv(Font.BOLD + Font.ITALIC);
      /** Wert aus Font */
      public final int nr;
      STYLE(int i) {
         nr=i;
      }
   }
   /**
    * @param listener
    *           hinzufügen
    */
   public synchronized void addActionListener(ActionListener listener) {
      actionListeners.add(listener);
   }
   @Override
   public Font getFont() {
      if (fontFont == null)
         fontFont=super.getFont();
      return fontFont;
   }
   /**
    * @return Scalefaktor 0.01f bis 1.99f
    */
   public double getStretch() {
      return getIntegerStretch().getValue() instanceof final Number n ? 1d + n.doubleValue() / 100d : 1d;
   }
   /*
    *
    */
   @Override
   public void propertyChange(PropertyChangeEvent evt) {
      if (evt.getNewValue() instanceof final Color c)
         getMustertext().setForeground(c);
      firePropertyChange(evt.getPropertyName(), evt.getOldValue(), evt.getNewValue());
   }
   /**
    * @param listener
    *           entfernen
    */
   public void removeActionListener(ActionListener listener) {
      actionListeners.remove(listener);
   }
   /**
    * @param familie_
    *           Name der Font Familie
    * @param size
    *           größe in Punkt
    * @param style_
    *           Stil-Auswahl aus Font.PLAIN, BOLD, ITALIC, or BOLD+ITALIC.
    */
   public void setFont(String familie_, float size, STYLE style_) {
      if (familie_ instanceof final String familie && !familie.isBlank() && style_ instanceof final STYLE style
               && size >= 0.01f) {
         final var isSameSize=Math.abs(size - fontSize) < 0.001f;
         if (familie.equalsIgnoreCase(fontFamily) && style.equals(fontStyle) && isSameSize)
            return;
         synchronized (fontFamily) {
            fontFamily=familie;
            fontStyle=style;
            fontSize=size;
         }
         final var diff=Math.abs(Math.round(fontSize) - fontSize);
         if (new Font(fontFamily, fontStyle.nr, Math.round(fontSize)) instanceof final Font font)
            fontFont=diff <= 0.02f ? font : font.deriveFont(fontSize);
         getMustertext().setFont(fontFont);
         fireActionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "Font changed"));
      }
   }
   /**
    * ComboBox mit allen Fonts auf dem System
    *
    * @return fontFamily
    */
   JComboBox<String> getComboBoxFamily() {
      if (comboBoxFamily == null) {
         comboBoxFamily=new JComboBox<>(
                  GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
         comboBoxFamily.setPreferredSize(new Dimension(200, 28));
         comboBoxFamily.addActionListener(_ -> {
            setFont((String) getComboBoxFamily().getSelectedItem(), fontSize, fontStyle);
            getPreferences().put(TAG_FONTFAMILY, fontFamily);
            syncPreferences();
         });
         comboBoxFamily.setSelectedItem(getPreferences().get(TAG_FONTFAMILY, fontFamily));
      }
      return comboBoxFamily;
   }
   private void fireActionPerformed(final ActionEvent e) {
      SwingUtilities.invokeLater(() -> {
         for (final ActionListener actionListener:actionListeners)
            actionListener.actionPerformed(e);
      });
   }
   @SuppressWarnings("null")
   private JComboBox<STYLE> getComboBoxStyle() {
      if (comboBoxStyle == null) {
         comboBoxStyle=new JComboBox<>(STYLE.values());
         comboBoxStyle.setMinimumSize(new Dimension(200, 28));
         comboBoxStyle.addActionListener(_ -> {
            if (getComboBoxStyle().getSelectedItem() instanceof final STYLE style && !style.equals(fontStyle)) {
               setFont(fontFamily, fontSize, style);
               getPreferences().put(TAG_FONTSTYLE, style.name());
               syncPreferences();
            }
         });
         comboBoxStyle.setSelectedItem(STYLE.valueOf(getPreferences().get(TAG_FONTSTYLE, STYLE.Normal.name())));
      }
      return (JComboBox<STYLE>) comboBoxStyle;
   }
   private IntegerView getIntegerStretch() {
      if (integerStretch == null) {
         integerStretch=new IntegerView("", "%", new SpinnerNumberModel(0, -50, 100, 1));
         integerStretch.addChangeListener(_ -> {
            if (getIntegerStretch().getValue() instanceof Integer i) { // getMustertext().repaint(100);
               getPreferences().putInt(TAG_FONTSTRECH, i);
               syncPreferences();
               fireActionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "Font changed"));
            }
         });
         integerStretch.setValue(getPreferences().getInt(TAG_FONTSTRECH, 0));
      }
      return integerStretch;
   }
   private JLabel getLblFamily() {
      if (lblFamily == null) {
         lblFamily=new JLabel("FontFamily:");
         lblFamily.setLabelFor(getComboBoxFamily());
      }
      return lblFamily;
   }
   private JLabel getLblSize() {
      if (lblSize == null) {
         lblSize=new JLabel("Size:");
         lblSize.setLabelFor(getSpinnerSize());
      }
      return lblSize;
   }
   private JLabel getLblStretch() {
      if (lblNewLabel == null) {
         lblNewLabel=new JLabel("Stretch:");
      }
      return lblNewLabel;
   }
   @SuppressWarnings("null")
   @NonNull
   private JLabel getLblStyle() {
      if (lblStyle == null) {
         lblStyle=new JLabel("Style:");
         lblStyle.setLabelFor(getComboBoxStyle());
      }
      return lblStyle;
   }
   /**
    * @return
    */
   @SuppressWarnings("null")
   @NonNull
   public JLabel getMustertext() {
      if (Mustertext == null) {
         Mustertext=new JLabel("Mustertext") {
            static private final long serialVersionUID=3166086304017612018L;
            @Override
            protected void paintComponent(Graphics g) {
               final var g2=(Graphics2D) g;
               g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
               final var dbl=getStretch();
               if (dbl != 1d) {
                  final var s=getWidth() / 2d;
                  g2.translate(s, 0);
                  g2.scale(dbl, 1);
                  g2.translate(-s, 0);
               }
               super.paintComponent(g);
            }
         };
         Mustertext.setBorder(new BevelBorder(BevelBorder.LOWERED));
         Mustertext.setHorizontalAlignment(SwingConstants.CENTER);
      }
      return Mustertext;
   }
   @SuppressWarnings("null")
   @NonNull
   private JPanel getPanel() {
      if (panel == null) {
         panel=new JPanel();
         final var gbl_panel=new GridBagLayout();
         gbl_panel.rowWeights=new double[] {0.0, 0.0};
         gbl_panel.columnWeights=new double[] {1.0, 1.0, 1.0, 1.0};
         panel.setLayout(gbl_panel);
         final var gbc_lblFontfamily=new GridBagConstraints();
         // gbc_lblFontfamily.weightx=0.2;
         gbc_lblFontfamily.fill=GridBagConstraints.HORIZONTAL;
         gbc_lblFontfamily.anchor=GridBagConstraints.WEST;
         gbc_lblFontfamily.insets=new Insets(0, 0, 5, 5);
         gbc_lblFontfamily.gridx=0;
         gbc_lblFontfamily.gridy=0;
         panel.add(getLblFamily(), gbc_lblFontfamily);
         final var gbc_lblSize=new GridBagConstraints();
         // gbc_lblSize.weightx=0.4;
         gbc_lblSize.fill=GridBagConstraints.HORIZONTAL;
         gbc_lblSize.anchor=GridBagConstraints.WEST;
         gbc_lblSize.insets=new Insets(0, 0, 5, 5);
         gbc_lblSize.gridx=1;
         gbc_lblSize.gridy=0;
         panel.add(getLblSize(), gbc_lblSize);
         final var gbc_lblStyle=new GridBagConstraints();
         // gbc_lblStyle.weightx=0.3;
         gbc_lblStyle.fill=GridBagConstraints.HORIZONTAL;
         gbc_lblStyle.anchor=GridBagConstraints.WEST;
         gbc_lblStyle.insets=new Insets(0, 0, 5, 5);
         gbc_lblStyle.gridx=2;
         gbc_lblStyle.gridy=0;
         panel.add(getLblStyle(), gbc_lblStyle);
         final var gbc_lblStretch=new GridBagConstraints();
         gbc_lblStretch.fill=GridBagConstraints.HORIZONTAL;
         gbc_lblStretch.anchor=GridBagConstraints.WEST;
         gbc_lblStretch.insets=new Insets(0, 0, 5, 5);
         gbc_lblStretch.gridx=3;
         gbc_lblStretch.gridy=0;
         panel.add(getLblStretch(), gbc_lblStretch);
         final var gbc_comboBoxFontFamily=new GridBagConstraints();
         gbc_comboBoxFontFamily.fill=GridBagConstraints.HORIZONTAL;
         gbc_comboBoxFontFamily.anchor=GridBagConstraints.EAST;
         gbc_comboBoxFontFamily.insets=new Insets(0, 5, 0, 5);
         gbc_comboBoxFontFamily.gridx=0;
         gbc_comboBoxFontFamily.gridy=1;
         panel.add(getComboBoxFamily(), gbc_comboBoxFontFamily);
         final var gbc_spinnerSize=new GridBagConstraints();
         gbc_spinnerSize.fill=GridBagConstraints.HORIZONTAL;
         gbc_spinnerSize.anchor=GridBagConstraints.EAST;
         gbc_spinnerSize.insets=new Insets(0, 5, 0, 5);
         gbc_spinnerSize.gridx=1;
         gbc_spinnerSize.gridy=1;
         panel.add(getSpinnerSize(), gbc_spinnerSize);
         final var gbc_comboBoxStyle=new GridBagConstraints();
         gbc_comboBoxStyle.fill=GridBagConstraints.HORIZONTAL;
         gbc_comboBoxStyle.insets=new Insets(0, 5, 0, 5);
         gbc_comboBoxStyle.gridx=2;
         gbc_comboBoxStyle.gridy=1;
         panel.add(getComboBoxStyle(), gbc_comboBoxStyle);
         final var gbc_integerStretch=new GridBagConstraints();
         gbc_integerStretch.insets=new Insets(0, 5, 0, 0);
         gbc_integerStretch.fill=GridBagConstraints.HORIZONTAL;
         gbc_integerStretch.anchor=GridBagConstraints.EAST;
         gbc_integerStretch.gridx=3;
         gbc_integerStretch.gridy=1;
         panel.add(getIntegerStretch(), gbc_integerStretch);
      }
      return panel;
   }
   @SuppressWarnings("null")
   @NonNull
   private Preferences getPreferences() {
      if ((preferences == null) && (Preferences.userNodeForPackage(this.getClass()) instanceof Preferences p))
         preferences=pName instanceof String n && !n.isEmpty() ? p.node(pName) : p;
      return preferences;
   }
   private void syncPreferences() {
      try {
         getPreferences().sync();
      } catch (final BackingStoreException _) { /* */}
   }
   @SuppressWarnings("null")
   @NonNull
   private JSpinner getSpinnerSize() {
      if (spinnerSize == null) {
         spinnerSize=new JSpinner(new SpinnerNumberModel(1f, 1f, 1000f, 1f));
         spinnerSize.setMinimumSize(new Dimension(400, 28));
         spinnerSize.addChangeListener(_ -> {
            if (getSpinnerSize().getValue() instanceof final Number n) {
               setFont(fontFamily, n.floatValue(), fontStyle);
               getPreferences().putFloat(TAG_FONTSIZE, fontSize);
               syncPreferences();
               fireActionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "Font changed"));
            }
            // System.out.println("Size:flush " + getPreferences().getFloat(TAG_FONTSIZE, fontSize));
         });
         spinnerSize.setValue(getPreferences().getFloat(TAG_FONTSIZE, fontSize));
      }
      return spinnerSize;
   }
   final private void initGUI() {
      setBorder(new EmptyBorder(5, 5, 5, 5));
      setPreferredSize(new Dimension(500, 150));
      setLayout(new BorderLayout(5, 5));
      add(getPanel(), BorderLayout.NORTH);
      add(getMustertext(), BorderLayout.CENTER);
   }
}
