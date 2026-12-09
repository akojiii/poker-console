package edu.usc.cis2103.poker;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.concurrent.CountDownLatch;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.DefaultListModel;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;

/** Graphical front end for the existing console poker rules. */
public final class PokerGuiApplication {
    private PokerGuiApplication() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> configureAndStart());
    }

    private static void configureAndStart() {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) { }
        new PregameFrame().setVisible(true);
    }

    private static final class PregameFrame extends JFrame {
        private static final Color INK = new Color(22, 31, 42);
        private static final Color PANEL = new Color(31, 43, 56);
        private static final Color GOLD = new Color(236, 190, 104);
        private static final Color MUTED = new Color(151, 166, 181);
        private final JTextField playerName = new JTextField("Player", 18);
        private final JSpinner startingChips = new JSpinner(new SpinnerNumberModel(500, 100, 10000, 100));
        private final JSpinner smallBlind = new JSpinner(new SpinnerNumberModel(10, 1, 100000, 1));
        private final JSpinner bigBlind = new JSpinner(new SpinnerNumberModel(20, 2, 200000, 1));
        private final JCheckBox dynamicBlindLevels = new JCheckBox("Increase blinds as hands are played");
        private final JSpinner handsPerBlindLevel = new JSpinner(new SpinnerNumberModel(5, 1, 100, 1));
        private final JSpinner blindIncreasePercent = new JSpinner(new SpinnerNumberModel(50, 10, 200, 10));
        private JLabel simulatedSummary;
        private final DefaultListModel<String> botModel = new DefaultListModel<>();
        private final JList<String> botList = new JList<>(botModel);
        private final JComboBox<String> botPicker = new JComboBox<>(new String[]{"Random Bot", "Cautious Bot", "Smart Bot", "Custom Bot"});
        private final JLabel seatCount = new JLabel();
        private BotStrategySettings customBotSettings = BotStrategySettings.customDefault();
        private JButton customSettingsButton;

        PregameFrame() {
            super("Texas Hold’em | Table Setup");
            setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            setSize(780, 610);
            setMinimumSize(new Dimension(720, 570));
            setLocationRelativeTo(null);
            getContentPane().setBackground(INK);
            setLayout(new BorderLayout(0, 18));

            JLabel title = new JLabel("Set up your table");
            title.setForeground(Color.WHITE);
            title.setFont(new Font("Segoe UI", Font.BOLD, 26));
            JLabel subtitle = new JLabel("Choose your seat, chips, and bot lineup before the first hand.");
            subtitle.setForeground(MUTED);
            subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            JPanel header = new JPanel();
            header.setOpaque(false);
            header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
            header.setBorder(BorderFactory.createEmptyBorder(24, 28, 0, 28));
            header.add(title);
            header.add(Box.createVerticalStrut(5));
            header.add(subtitle);
            add(header, BorderLayout.NORTH);

            JPanel content = new JPanel(new BorderLayout(18, 0));
            content.setOpaque(false);
            content.setBorder(BorderFactory.createEmptyBorder(0, 28, 0, 28));
            content.add(buildSettings(), BorderLayout.WEST);
            content.add(buildBots(), BorderLayout.CENTER);
            add(content, BorderLayout.CENTER);

            JButton start = PokerTableFrame.actionButton("Start game");
            PokerTableFrame.styleButton(start, new Color(55, 135, 104), Color.WHITE);
            start.addActionListener(event -> startTable());
            JPanel footer = new JPanel(new BorderLayout());
            footer.setOpaque(false);
            footer.setBorder(BorderFactory.createEmptyBorder(0, 28, 24, 28));
            simulatedSummary = new JLabel(blindSummary());
            simulatedSummary.setForeground(MUTED);
            simulatedSummary.setFont(new Font("Segoe UI", Font.BOLD, 10));
            footer.add(simulatedSummary, BorderLayout.WEST);
            footer.add(start, BorderLayout.EAST);
            add(footer, BorderLayout.SOUTH);

            botModel.addElement("Random Bot");
            botModel.addElement("Cautious Bot");
            botModel.addElement("Smart Bot");
            updateSeatCount();
        }

        private JPanel buildSettings() {
            JPanel panel = settingsCard("PLAYER SETTINGS");
            panel.setPreferredSize(new Dimension(260, 370));
            addField(panel, "Your name", playerName);
            addField(panel, "Starting chips", startingChips);
            addCompactField(panel, "Small blind", smallBlind);
            addCompactField(panel, "Big blind", bigBlind);
            styleSettingCheck(dynamicBlindLevels);
            dynamicBlindLevels.setBorder(BorderFactory.createEmptyBorder(9, 0, 2, 0));
            dynamicBlindLevels.addActionListener(event -> updateBlindControls());
            panel.add(dynamicBlindLevels);
            addCompactField(panel, "Level length · hands", handsPerBlindLevel);
            addCompactField(panel, "Increase per level · %", blindIncreasePercent);
            JLabel rule = new JLabel("Optional tournament-style blind levels.");
            rule.setForeground(MUTED);
            rule.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            rule.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
            panel.add(rule);
            smallBlind.addChangeListener(event -> updateBlindSummary());
            bigBlind.addChangeListener(event -> updateBlindSummary());
            handsPerBlindLevel.addChangeListener(event -> updateBlindSummary());
            blindIncreasePercent.addChangeListener(event -> updateBlindSummary());
            updateBlindControls();
            return panel;
        }

        private void addCompactField(JPanel panel, String caption, JSpinner spinner) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            JLabel label = new JLabel(caption);
            label.setForeground(MUTED);
            label.setFont(new Font("Segoe UI", Font.BOLD, 10));
            spinner.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            spinner.setPreferredSize(new Dimension(82, 28));
            if (spinner.getEditor() instanceof JSpinner.DefaultEditor editor) {
                editor.getTextField().setHorizontalAlignment(SwingConstants.LEFT);
                editor.getTextField().setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
                editor.getTextField().setBackground(new Color(18, 27, 37));
                editor.getTextField().setForeground(Color.WHITE);
            }
            row.add(label, BorderLayout.CENTER);
            row.add(spinner, BorderLayout.EAST);
            panel.add(row);
        }

        private void updateBlindControls() {
            boolean enabled = dynamicBlindLevels.isSelected();
            handsPerBlindLevel.setEnabled(enabled);
            blindIncreasePercent.setEnabled(enabled);
            updateBlindSummary();
        }

        private void updateBlindSummary() {
            if (simulatedSummary != null) simulatedSummary.setText(blindSummary());
        }

        private String blindSummary() {
            String summary = "SIMULATED CHIPS ONLY  ·  " + smallBlind.getValue() + " / " + bigBlind.getValue() + " STARTING BLINDS";
            return dynamicBlindLevels.isSelected()
                    ? summary + "  ·  +" + blindIncreasePercent.getValue() + "% EVERY " + handsPerBlindLevel.getValue() + " HANDS"
                    : summary;
        }

        private JPanel buildBots() {
            JPanel panel = settingsCard("BOT LINEUP");
            botList.setBackground(new Color(18, 27, 37));
            botList.setForeground(Color.WHITE);
            botList.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            botList.setSelectionBackground(new Color(65, 100, 93));
            botList.setSelectionForeground(Color.WHITE);
            botList.setFixedCellHeight(38);
            botList.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            JScrollPane scroll = new JScrollPane(botList);
            scroll.getViewport().setBackground(new Color(18, 27, 37));
            scroll.setBorder(BorderFactory.createLineBorder(new Color(58, 74, 91)));
            panel.add(scroll);

            botPicker.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            botPicker.setPreferredSize(new Dimension(165, 34));
            JPanel editRow = new JPanel(new BorderLayout(7, 0));
            editRow.setOpaque(false);
            editRow.setBorder(BorderFactory.createEmptyBorder(10, 0, 4, 0));
            editRow.add(botPicker, BorderLayout.CENTER);
            JButton add = smallButton("Add bot");
            PokerTableFrame.styleButton(add, new Color(55, 135, 104), Color.WHITE);
            add.addActionListener(event -> {
                if (botModel.size() >= 7) {
                    JOptionPane.showMessageDialog(this, "A table can have at most seven bots.");
                    return;
                }
                botModel.addElement((String) botPicker.getSelectedItem());
                updateSeatCount();
                updateCustomSettingsVisibility();
            });
            editRow.add(add, BorderLayout.EAST);
            panel.add(editRow);

            JPanel bottom = new JPanel(new BorderLayout());
            bottom.setOpaque(false);
            seatCount.setForeground(GOLD);
            seatCount.setFont(new Font("Segoe UI", Font.BOLD, 11));
            bottom.add(seatCount, BorderLayout.WEST);
            JButton remove = smallButton("Remove");
            PokerTableFrame.styleButton(remove, new Color(65, 83, 98), Color.WHITE);
            remove.addActionListener(event -> {
                int selected = botList.getSelectedIndex();
                if (selected < 0) return;
                if (botModel.size() <= 1) {
                    JOptionPane.showMessageDialog(this, "Keep at least one bot at the table.");
                    return;
                }
                botModel.remove(selected);
                updateSeatCount();
                updateCustomSettingsVisibility();
            });
            JPanel bottomActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            bottomActions.setOpaque(false);
            customSettingsButton = smallButton("Custom bot settings");
            PokerTableFrame.styleButton(customSettingsButton, new Color(65, 83, 98), Color.WHITE);
            customSettingsButton.addActionListener(event -> openCustomBotSettings());
            botPicker.addActionListener(event -> updateCustomSettingsVisibility());
            bottomActions.add(customSettingsButton);
            bottomActions.add(remove);
            bottom.add(bottomActions, BorderLayout.EAST);
            panel.add(bottom);
            updateCustomSettingsVisibility();
            return panel;
        }

        private void updateCustomSettingsVisibility() {
            if (customSettingsButton == null) return;
            boolean present = false;
            for (int index = 0; index < botModel.size(); index++) {
                if ("Custom Bot".equals(botModel.get(index))) { present = true; break; }
            }
            boolean selected = "Custom Bot".equals(botPicker.getSelectedItem());
            customSettingsButton.setVisible(true);
            customSettingsButton.setEnabled(present || selected);
            customSettingsButton.setToolTipText(present || selected ? "Tune Custom Bot only."
                    : "Select Custom Bot to edit its settings.");
        }

        private void openCustomBotSettings() {
            JSpinner samples = new JSpinner(new SpinnerNumberModel(customBotSettings.equitySamples(), 40, 1200, 40));
            JSlider aggression = new JSlider(0, 100, customBotSettings.aggressionPercent());
            JSlider riskTolerance = new JSlider(0, 100, customBotSettings.riskTolerancePercent());
            JPanel form = new JPanel();
            form.setBackground(new Color(31, 43, 56));
            form.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
            form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
            JLabel intro = new JLabel("These settings affect Custom Bot only. Smart Bot keeps its default strategy.");
            intro.setForeground(new Color(191, 202, 211));
            intro.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            intro.setAlignmentX(LEFT_ALIGNMENT);
            form.add(intro);
            form.add(Box.createVerticalStrut(12));
            addSettingSlider(form, "Aggression", aggression);
            addSettingSlider(form, "Risk tolerance", riskTolerance);
            addSettingSpinner(form, "Equity samples · higher is steadier but slower", samples);
            int result = JOptionPane.showConfirmDialog(this, form, "Custom Bot settings",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result == JOptionPane.OK_OPTION) {
                customBotSettings = new BotStrategySettings((Integer) samples.getValue(), aggression.getValue(),
                        riskTolerance.getValue());
            }
        }

        private void addSettingSlider(JPanel parent, String caption, JSlider slider) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            JLabel label = new JLabel(caption);
            label.setForeground(Color.WHITE);
            label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            JLabel value = new JLabel(slider.getValue() + "%");
            value.setForeground(new Color(236, 190, 104));
            value.setPreferredSize(new Dimension(42, 22));
            value.setHorizontalAlignment(SwingConstants.RIGHT);
            slider.setMajorTickSpacing(slider.getMaximum() <= 60 ? 10 : 20);
            slider.setPaintTicks(true);
            slider.setOpaque(false);
            slider.addChangeListener(event -> value.setText(slider.getValue() + "%"));
            makeTrackClickable(slider);
            row.add(label, BorderLayout.WEST); row.add(slider, BorderLayout.CENTER); row.add(value, BorderLayout.EAST);
            parent.add(row); parent.add(Box.createVerticalStrut(5));
        }

        private void addSettingSpinner(JPanel parent, String caption, JSpinner spinner) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            JLabel label = new JLabel(caption);
            label.setForeground(Color.WHITE);
            label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            spinner.setPreferredSize(new Dimension(110, 28));
            row.add(label, BorderLayout.WEST); row.add(spinner, BorderLayout.EAST);
            parent.add(row); parent.add(Box.createVerticalStrut(5));
        }

        private void styleSettingCheck(JCheckBox check) {
            check.setOpaque(false);
            check.setForeground(Color.WHITE);
            check.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            check.setAlignmentX(LEFT_ALIGNMENT);
        }

        private void makeTrackClickable(JSlider slider) {
            MouseAdapter pointerHandler = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent event) { setSliderFromPointer(slider, event); }
                @Override public void mouseDragged(MouseEvent event) { setSliderFromPointer(slider, event); }
            };
            slider.addMouseListener(pointerHandler);
            slider.addMouseMotionListener(pointerHandler);
        }

        private void setSliderFromPointer(JSlider slider, MouseEvent event) {
            Insets insets = slider.getInsets();
            int trackStart = insets.left + 9;
            int trackEnd = slider.getWidth() - insets.right - 9;
            if (trackEnd <= trackStart) return;
            int x = Math.max(trackStart, Math.min(trackEnd, event.getX()));
            double fraction = (x - trackStart) / (double) (trackEnd - trackStart);
            int range = slider.getMaximum() - slider.getMinimum();
            slider.setValue(slider.getMinimum() + (int) Math.round(fraction * range));
        }

        private JPanel settingsCard(String heading) {
            JPanel panel = new JPanel();
            panel.setBackground(PANEL);
            panel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(58, 74, 91)),
                    BorderFactory.createEmptyBorder(15, 15, 15, 15)));
            panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
            JLabel title = new JLabel(heading);
            title.setForeground(GOLD);
            title.setFont(new Font("Segoe UI", Font.BOLD, 11));
            title.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
            panel.add(title);
            return panel;
        }

        private void addField(JPanel panel, String caption, java.awt.Component field) {
            JLabel label = new JLabel(caption);
            label.setForeground(MUTED);
            label.setFont(new Font("Segoe UI", Font.BOLD, 11));
            label.setBorder(BorderFactory.createEmptyBorder(8, 0, 5, 0));
            panel.add(label);
            if (field instanceof JTextField text) {
                text.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                text.setBackground(new Color(18, 27, 37));
                text.setForeground(Color.WHITE);
                text.setCaretColor(Color.WHITE);
                text.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(58, 74, 91)),
                        BorderFactory.createEmptyBorder(4, 8, 4, 8)));
                text.setPreferredSize(new Dimension(205, 34));
                text.setMaximumSize(new Dimension(205, 34));
            }
            if (field instanceof JSpinner spinner) {
                spinner.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                spinner.setPreferredSize(new Dimension(205, 34));
                spinner.setMaximumSize(new Dimension(205, 34));
                if (spinner.getEditor() instanceof JSpinner.DefaultEditor editor) {
                    editor.getTextField().setHorizontalAlignment(SwingConstants.LEFT);
                    editor.getTextField().setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                    editor.getTextField().setBackground(new Color(18, 27, 37));
                    editor.getTextField().setForeground(Color.WHITE);
                }
            }
            panel.add(field);
        }

        private JButton smallButton(String text) {
            JButton button = new JButton(text);
            button.setFont(new Font("Segoe UI", Font.BOLD, 11));
            button.setFocusPainted(false);
            button.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            return button;
        }

        private void updateSeatCount() {
            seatCount.setText((botModel.size() + 1) + " / 8 seats  ·  " + botModel.size() + " bots");
        }

        private void startTable() {
            int small = (Integer) smallBlind.getValue();
            int big = (Integer) bigBlind.getValue();
            if (big < small) {
                JOptionPane.showMessageDialog(this, "The big blind must be at least the small blind.",
                        "Check blind settings", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String name = playerName.getText().trim();
            if (name.isEmpty()) name = "Player";
            List<String> bots = new ArrayList<>();
            for (int index = 0; index < botModel.size(); index++) bots.add(botModel.get(index));
            dispose();
            new PokerTableFrame(name, bots, (Integer) startingChips.getValue(), customBotSettings,
                    small, big, dynamicBlindLevels.isSelected(), (Integer) handsPerBlindLevel.getValue(),
                    (Integer) blindIncreasePercent.getValue()).startGame();
        }
    }

    private static final class PokerTableFrame extends JFrame {
        private static final Color INK = new Color(22, 31, 42);
        private static final Color MUTED = new Color(151, 166, 181);
        private static final Color GOLD = new Color(236, 190, 104);
        private static final long MIN_BOT_PAUSE_MS = 1000;
        private static final long MAX_BOT_PAUSE_MS = 6000;
        private static final Pattern CARD_PATTERN = Pattern.compile("(10|[2-9JQKA]) of (Clubs|Diamonds|Hearts|Spades)", Pattern.CASE_INSENSITIVE);
        private static final Pattern SHOWDOWN_ODDS_PATTERN = Pattern.compile(
                "^Showdown odds:\\s*(.+?)\\s*[—–-]\\s*(\\d+(?:\\.\\d+)?)% win,\\s*(\\d+(?:\\.\\d+)?)% equity$",
                Pattern.CASE_INSENSITIVE);
        private static final Pattern BLINDS_PATTERN = Pattern.compile("Blinds posted: (\\d+) / (\\d+) simulated chips\\.");
        private static final Pattern STACK_PATTERN = Pattern.compile("^\\s*(.+?):\\s*(\\d+) chips(?: \\[(.+?)\\])?\\s*$");
        private static final Pattern PLAIN_STACK_PATTERN = Pattern.compile("^\\s*(.+?):\\s*(\\d+)\\s*$");
        private static final Pattern RAISE_PROMPT_PATTERN = Pattern.compile("Raise by how many chips\\? Minimum raise: (\\d+): ");

        private final String playerName;
        private final int startingChips;
        private final BotStrategySettings strategySettings;
        private final int startingSmallBlind;
        private final int startingBigBlind;
        private final boolean dynamicBlinds;
        private final int handsPerBlindLevel;
        private final int blindIncreasePercent;
        private final JLabel blindsLabel = new JLabel();
        private final List<String> botTypes;
        private final int tableSize;
        private final Map<String, Seat> seats = new LinkedHashMap<>();
        private final List<CardFace> board = new ArrayList<>();
        private final TableCanvas tableCanvas = new TableCanvas();
        private final JTextArea activity = new JTextArea();
        private final JLabel phaseLabel = new JLabel("Waiting to deal");
        private final JLabel potLabel = new JLabel("0");
        private final JLabel betLabel = new JLabel("0");
        private final JLabel callLabel = new JLabel("0");
        private final JLabel minRaiseLabel = new JLabel("20");
        private final JLabel promptLabel = new JLabel("Starting game…");
        private final JTextField amountField = new JTextField(9);
        private final JButton foldButton = actionButton("Fold");
        private final JButton checkButton = actionButton("Check");
        private final JButton callButton = actionButton("Call");
        private final JButton raiseButton = actionButton("Raise");
        private final JButton allInButton = actionButton("All-in");
        private final JButton sendAmountButton = actionButton("Submit");
        private final JButton revealStreetButton = actionButton("Show flop");
        private final JButton nextButton = actionButton("Next hand");
        private final JButton searchButton = actionButton("Search player");
        private final JButton quitButton = actionButton("Quit");
        private final JPanel actionButtons = new JPanel();
        private final JPanel nextButtons = new JPanel();
        private final JPanel revealButtons = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        private final JPanel amountRow = new JPanel();
        private final JPanel quickSizeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        private final JPanel sliderRow = new JPanel(new BorderLayout(8, 0));
        private final JPanel amountEntryRow = new JPanel(new BorderLayout(8, 0));
        private final JLabel amountLabel = new JLabel("Raise to");
        private final JSlider raiseSlider = new JSlider(0, 1000, 0);
        private PipedOutputStream inputWriter;
        private PrintStream originalOut;
        private InputStream originalIn;
        private int pot;
        private int currentBet;
        private int currentSmallBlind = 10;
        private int currentBigBlind = 20;
        private int callAmount;
        private int minimumRaise = 20;
        private int handNumber;
        private String stage = "PRE-FLOP";
        private String currentActor = "";
        private String winnerMessage = "";
        private boolean showOpponentCards;
        private boolean waitingForRaiseAmount;
        private boolean waitingForSearch;
        private boolean raiseSubmittedWithAmount;
        private boolean syncingWager;
        private int minimumWagerTarget;
        private int maximumWagerTarget;
        private boolean finished;
        private boolean readingStacks;
        private Timer chipAnimationTimer;
        private volatile CountDownLatch boardRevealGate;

        PokerTableFrame(String playerName, List<String> botTypes, int startingChips, BotStrategySettings strategySettings,
                        int startingSmallBlind, int startingBigBlind, boolean dynamicBlinds,
                        int handsPerBlindLevel, int blindIncreasePercent) {
            super("Texas Hold’em | Poker Table");
            this.playerName = playerName;
            this.botTypes = List.copyOf(botTypes);
            this.startingChips = startingChips;
            this.strategySettings = strategySettings;
            this.startingSmallBlind = startingSmallBlind;
            this.startingBigBlind = startingBigBlind;
            this.dynamicBlinds = dynamicBlinds;
            this.handsPerBlindLevel = handsPerBlindLevel;
            this.blindIncreasePercent = blindIncreasePercent;
            this.tableSize = botTypes.size() + 1;
            createSeats();
            buildWindow();
        }

        private void createSeats() {
            addSeat(playerName, true);
            for (String type : botTypes) addSeat(uniqueBotName(type), false);
        }

        private String uniqueBotName(String base) {
            String candidate = base;
            int suffix = 2;
            while (seats.containsKey(candidate)) candidate = base + " " + suffix++;
            return candidate;
        }

        private void addSeat(String name, boolean human) { seats.put(name, new Seat(name, human, startingChips)); }

        private void buildWindow() {
            setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            setMinimumSize(new Dimension(1024, 660));
            setSize(Math.min(1320, screen.width - 20), Math.min(840, screen.height - 20));
            setLocationRelativeTo(null);
            getContentPane().setBackground(INK);
            setLayout(new BorderLayout(14, 14));

            JPanel header = new JPanel(new BorderLayout());
            header.setBackground(INK);
            header.setBorder(BorderFactory.createEmptyBorder(16, 22, 0, 22));
            JLabel title = new JLabel("TEXAS HOLD’EM");
            title.setForeground(Color.WHITE);
            title.setFont(new Font("Segoe UI", Font.BOLD, 22));
            phaseLabel.setForeground(GOLD);
            phaseLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
            phaseLabel.setOpaque(true);
            phaseLabel.setBackground(new Color(31, 43, 56));
            phaseLabel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(74, 101, 90)),
                    BorderFactory.createEmptyBorder(7, 12, 7, 12)));
            blindsLabel.setText("SIMULATED CHIPS ONLY  ·  " + startingSmallBlind + " / " + startingBigBlind + " BLINDS");
            blindsLabel.setForeground(MUTED);
            blindsLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            JPanel headings = new JPanel();
            headings.setOpaque(false);
            headings.setLayout(new BoxLayout(headings, BoxLayout.Y_AXIS));
            headings.add(title);
            headings.add(Box.createVerticalStrut(3));
            headings.add(blindsLabel);
            header.add(headings, BorderLayout.WEST);
            header.add(phaseLabel, BorderLayout.EAST);
            add(header, BorderLayout.NORTH);

            add(tableCanvas, BorderLayout.CENTER);
            add(buildSidebar(), BorderLayout.EAST);
            add(buildControls(), BorderLayout.SOUTH);

            for (JButton button : List.of(foldButton, checkButton, callButton, raiseButton, allInButton,
                    sendAmountButton, revealStreetButton, nextButton, searchButton, quitButton)) button.setFocusable(false);
            styleButton(foldButton, new Color(167, 65, 74), Color.WHITE);
            styleButton(checkButton, new Color(72, 94, 108), Color.WHITE);
            styleButton(callButton, new Color(55, 135, 104), Color.WHITE);
            styleButton(raiseButton, new Color(229, 181, 96), new Color(30, 39, 46));
            styleButton(allInButton, new Color(115, 83, 155), Color.WHITE);
            styleButton(sendAmountButton, new Color(229, 181, 96), new Color(30, 39, 46));
            styleButton(revealStreetButton, new Color(55, 135, 104), Color.WHITE);
            styleButton(nextButton, new Color(55, 135, 104), Color.WHITE);
            styleButton(searchButton, new Color(72, 94, 108), Color.WHITE);
            styleButton(quitButton, new Color(54, 66, 78), Color.WHITE);
            foldButton.addActionListener(e -> sendAction("fold"));
            checkButton.addActionListener(e -> sendAction("check"));
            callButton.addActionListener(e -> sendAction("call"));
            allInButton.addActionListener(e -> sendAction("all-in"));
            raiseButton.addActionListener(e -> beginRaise());
            sendAmountButton.addActionListener(e -> submitText());
            amountField.addActionListener(e -> submitText());
            nextButton.addActionListener(e -> chooseNext("y"));
            searchButton.addActionListener(e -> chooseNext("s"));
            quitButton.addActionListener(e -> chooseNext("n"));
            addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) {
                    int answer = JOptionPane.showConfirmDialog(PokerTableFrame.this,
                            "Close the poker table?", "Exit game", JOptionPane.YES_NO_OPTION);
                    if (answer == JOptionPane.YES_OPTION) System.exit(0);
                }
            });
            setActionMode(false);
            setNextMode(false);
            revealButtons.setVisible(false);
            setAmountMode(false);
            setVisible(true);
        }

        private JPanel buildSidebar() {
            JPanel side = new JPanel(new BorderLayout(0, 12));
            side.setBackground(INK);
            side.setPreferredSize(new Dimension(290, 100));
            side.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 18));

            JPanel stats = new JPanel();
            stats.setBackground(new Color(31, 43, 56));
            stats.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(58, 74, 91)),
                    BorderFactory.createEmptyBorder(14, 16, 14, 16)));
            stats.setLayout(new BoxLayout(stats, BoxLayout.Y_AXIS));
            addStat(stats, "POT", potLabel, GOLD);
            addStat(stats, "BET TO MATCH", betLabel, Color.WHITE);
            addStat(stats, "YOUR CALL", callLabel, Color.WHITE);
            addStat(stats, "MINIMUM RAISE", minRaiseLabel, Color.WHITE);
            side.add(stats, BorderLayout.NORTH);

            JLabel logTitle = new JLabel("HAND ACTIVITY");
            logTitle.setForeground(GOLD);
            logTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
            activity.setEditable(false);
            activity.setLineWrap(true);
            activity.setWrapStyleWord(true);
            activity.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
            activity.setBackground(new Color(18, 27, 37));
            activity.setForeground(new Color(218, 226, 234));
            activity.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            JScrollPane scroll = new JScrollPane(activity);
            scroll.setBorder(BorderFactory.createLineBorder(new Color(58, 74, 91)));
            JPanel logPanel = new JPanel(new BorderLayout(0, 7));
            logPanel.setBackground(INK);
            logPanel.add(logTitle, BorderLayout.NORTH);
            logPanel.add(scroll, BorderLayout.CENTER);
            side.add(logPanel, BorderLayout.CENTER);
            return side;
        }

        private void addStat(JPanel parent, String label, JLabel value, Color color) {
            JLabel caption = new JLabel(label);
            caption.setForeground(MUTED);
            caption.setFont(new Font("Segoe UI", Font.BOLD, 10));
            value.setForeground(color);
            value.setFont(new Font("Segoe UI", Font.BOLD, 22));
            value.setAlignmentX(LEFT_ALIGNMENT);
            parent.add(caption);
            parent.add(value);
            parent.add(Box.createVerticalStrut(9));
        }

        private JPanel buildControls() {
            JPanel outer = new JPanel(new BorderLayout(0, 8));
            outer.setBackground(INK);
            outer.setBorder(BorderFactory.createEmptyBorder(0, 22, 18, 22));
            promptLabel.setForeground(Color.WHITE);
            promptLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
            promptLabel.setOpaque(true);
            promptLabel.setBackground(INK);
            promptLabel.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            outer.add(promptLabel, BorderLayout.NORTH);

            actionButtons.setOpaque(false);
            actionButtons.add(foldButton); actionButtons.add(checkButton); actionButtons.add(callButton);
            actionButtons.add(raiseButton); actionButtons.add(allInButton);
            nextButtons.setOpaque(false);
            nextButtons.add(nextButton); nextButtons.add(searchButton); nextButtons.add(quitButton);
            revealButtons.setOpaque(false);
            revealButtons.add(revealStreetButton);
            revealStreetButton.addActionListener(event -> {
                CountDownLatch gate = boardRevealGate;
                if (gate != null) {
                    boardRevealGate = null;
                    revealStreetButton.setEnabled(false);
                    revealButtons.setVisible(false);
                    promptLabel.setText("Revealing the next community cards…");
                    gate.countDown();
                }
            });
            amountRow.setOpaque(false);
            amountRow.setLayout(new BoxLayout(amountRow, BoxLayout.Y_AXIS));
            quickSizeRow.setOpaque(false);
            quickSizeRow.add(quickSizeButton("Min", 0));
            quickSizeRow.add(quickSizeButton("½ Pot", 0.50));
            quickSizeRow.add(quickSizeButton("¾ Pot", 0.75));
            quickSizeRow.add(quickSizeButton("Pot", 1.00));
            quickSizeRow.add(quickSizeButton("Max", -1));
            sliderRow.setOpaque(false);
            raiseSlider.setOpaque(false);
            raiseSlider.setPaintTicks(false);
            raiseSlider.addChangeListener(event -> {
                if (!syncingWager && !waitingForSearch) {
                    int target = sliderValueToTarget(raiseSlider.getValue());
                    amountField.setText(Integer.toString(target));
                    amountLabel.setText("Raise to " + target);
                }
            });
            raiseSlider.addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent event) {
                    updateSliderFromPointer(event);
                }
            });
            raiseSlider.addMouseMotionListener(new MouseAdapter() {
                @Override public void mouseDragged(MouseEvent event) {
                    updateSliderFromPointer(event);
                }
            });
            amountLabel.setForeground(MUTED);
            amountLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
            sliderRow.add(amountLabel, BorderLayout.WEST);
            sliderRow.add(raiseSlider, BorderLayout.CENTER);
            amountField.setBackground(new Color(31, 43, 56));
            amountField.setForeground(Color.WHITE);
            amountField.setCaretColor(Color.WHITE);
            amountField.setColumns(7);
            amountField.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(86, 107, 127)),
                    BorderFactory.createEmptyBorder(6, 8, 6, 8)));
            amountEntryRow.setOpaque(false);
            amountEntryRow.add(new JLabel(""), BorderLayout.WEST);
            amountEntryRow.add(amountField, BorderLayout.CENTER);
            sendAmountButton.setText("Search");
            amountEntryRow.add(sendAmountButton, BorderLayout.EAST);
            amountRow.add(quickSizeRow);
            amountRow.add(sliderRow);
            amountRow.add(amountEntryRow);

            JPanel mainActions = new JPanel(new BorderLayout());
            mainActions.setOpaque(false);
            mainActions.add(actionButtons, BorderLayout.WEST);
            mainActions.add(revealButtons, BorderLayout.CENTER);
            mainActions.add(nextButtons, BorderLayout.EAST);
            JPanel controls = new JPanel(new BorderLayout(0, 4));
            controls.setOpaque(false);
            controls.add(mainActions, BorderLayout.NORTH);
            controls.add(amountRow, BorderLayout.CENTER);
            outer.add(controls, BorderLayout.CENTER);
            raiseButton.setText("Raise");
            sendAmountButton.setVisible(false);
            return outer;
        }

        private JButton quickSizeButton(String label, double fraction) {
            JButton button = actionButton(label);
            button.setFont(new Font("Segoe UI", Font.BOLD, 10));
            button.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            styleButton(button, new Color(65, 83, 98), Color.WHITE);
            button.addActionListener(event -> setQuickWagerSize(fraction));
            return button;
        }

        private static JButton actionButton(String text) {
            JButton button = new JButton(text);
            button.setFont(new Font("Segoe UI", Font.BOLD, 12));
            button.setForeground(new Color(27, 36, 45));
            button.setBackground(new Color(233, 190, 112));
            button.setOpaque(true);
            button.setContentAreaFilled(true);
            button.setBorderPainted(false);
            button.setFocusPainted(false);
            button.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
            return button;
        }

        private static void styleButton(JButton button, Color background, Color foreground) {
            button.setBackground(background);
            button.setForeground(foreground);
            button.setOpaque(true);
            button.setContentAreaFilled(true);
            button.setBorderPainted(false);
        }

        void startGame() {
            try {
                PipedInputStream gameInput = new PipedInputStream(4096);
                inputWriter = new PipedOutputStream(gameInput);
                originalOut = System.out;
                originalIn = System.in;
                System.setIn(gameInput);
                System.setOut(new PrintStream(new GameOutputBridge(this), true, StandardCharsets.UTF_8));
                PokerGame.getInstance().setBlindSettings(startingSmallBlind, startingBigBlind, dynamicBlinds,
                        handsPerBlindLevel, blindIncreasePercent);
                PokerGame.getInstance().setBoardRevealHandler(this::awaitBoardReveal);
                Thread gameThread = new Thread(() -> {
                    String botSetup = String.join(",", botTypes);
                    String[] setup = {"--gui-setup", playerName, Integer.toString(startingChips), botSetup,
                        Integer.toString(strategySettings.equitySamples()), Integer.toString(strategySettings.aggressionPercent()),
                        Integer.toString(strategySettings.riskTolerancePercent())};
                    try { PokerApplication.main(setup); }
                    catch (Throwable error) { receiveText("Game error: " + error.getMessage(), true); }
                    finally {
                        PokerGame.getInstance().setBoardRevealHandler(null);
                        System.setOut(originalOut);
                        System.setIn(originalIn);
                    }
                }, "poker-rules-engine");
                gameThread.setDaemon(true);
                gameThread.start();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Could not start the poker game: " + ex.getMessage(),
                        "Startup error", JOptionPane.ERROR_MESSAGE);
                dispose();
            }
        }

        private void sendAction(String action) {
            waitingForRaiseAmount = false;
            waitingForSearch = false;
            setActionMode(false);
            setAmountMode(false);
            promptLabel.setText("Action sent: " + action + "  ·  Waiting for the table…");
            sendInput(action + "\n");
        }

        private void beginRaise() {
            submitWager();
        }

        private void submitWager() {
            Seat self = seats.get(playerName);
            if (self == null) return;
            int target;
            try {
                target = Integer.parseInt(amountField.getText().trim());
            } catch (NumberFormatException ex) {
                promptLabel.setText("Choose a bet size or enter a raise-to amount.");
                return;
            }
            int minimumTarget = currentBet + minimumRaise;
            int maximumTarget = self.roundBet + self.chips;
            if (target < minimumTarget) {
                promptLabel.setText("The minimum raise is to " + minimumTarget + " chips.");
                return;
            }
            if (target > maximumTarget) {
                promptLabel.setText("Your maximum raise-to is " + maximumTarget + " chips.");
                return;
            }
            int raiseBy = target - currentBet;
            waitingForRaiseAmount = false;
            waitingForSearch = false;
            raiseSubmittedWithAmount = true;
            setActionMode(false);
            setAmountMode(false);
            promptLabel.setText((callAmount > 0 ? "Raising" : "Betting") + " to " + target + " chips…");
            sendInput("raise\n" + raiseBy + "\n");
        }

        private void setQuickWagerSize(double fraction) {
            Seat self = seats.get(playerName);
            if (self == null) return;
            int minimumTarget = currentBet + minimumRaise;
            int maximumTarget = self.roundBet + self.chips;
            int target;
            if (fraction < 0) {
                target = maximumTarget;
            } else if (fraction == 0) {
                target = minimumTarget;
            } else {
                int toCall = Math.max(0, currentBet - self.roundBet);
                int potAfterCall = pot + toCall;
                int raiseBy = Math.max(minimumRaise, (int) Math.round(potAfterCall * fraction));
                target = currentBet + raiseBy;
            }
            target = Math.max(minimumTarget, Math.min(maximumTarget, target));
            selectWagerTarget(target);
        }

        private void configureWagerControls() {
            Seat self = seats.get(playerName);
            if (self == null) return;
            minimumWagerTarget = currentBet + minimumRaise;
            maximumWagerTarget = Math.max(minimumWagerTarget, self.roundBet + self.chips);
            syncingWager = true;
            raiseSlider.setValue(0);
            amountField.setText(Integer.toString(minimumWagerTarget));
            amountLabel.setText("Raise to " + minimumWagerTarget);
            syncingWager = false;
        }

        private int sliderValueToTarget(int value) {
            return minimumWagerTarget + (int) Math.round(
                    (maximumWagerTarget - minimumWagerTarget) * (value / 1000.0));
        }

        private int targetToSliderValue(int target) {
            int range = maximumWagerTarget - minimumWagerTarget;
            if (range <= 0) return 0;
            return (int) Math.round((target - minimumWagerTarget) * 1000.0 / range);
        }

        private void updateSliderFromPointer(MouseEvent event) {
            if (waitingForSearch || !raiseSlider.isEnabled()) return;
            Insets insets = raiseSlider.getInsets();
            int trackStart = insets.left + 9;
            int trackEnd = raiseSlider.getWidth() - insets.right - 9;
            if (trackEnd <= trackStart) return;
            int pointerX = Math.max(trackStart, Math.min(trackEnd, event.getX()));
            int value = (int) Math.round((pointerX - trackStart) * 1000.0 / (trackEnd - trackStart));
            raiseSlider.setValue(value);
        }

        private void selectWagerTarget(int target) {
            syncingWager = true;
            raiseSlider.setValue(targetToSliderValue(target));
            amountField.setText(Integer.toString(target));
            amountLabel.setText("Raise to " + target);
            syncingWager = false;
        }

        private void submitText() {
            String value = amountField.getText().trim();
            if (value.isEmpty()) return;
            if (waitingForRaiseAmount) {
                try {
                    if (Integer.parseInt(value) < minimumRaise) {
                        promptLabel.setText("Raise at least " + minimumRaise + " chips.");
                        return;
                    }
                } catch (NumberFormatException ex) {
                    promptLabel.setText("Enter a whole number of chips.");
                    return;
                }
                waitingForRaiseAmount = false;
                setAmountMode(false);
                sendInput(value + "\n");
            } else if (waitingForSearch) {
                waitingForSearch = false;
                setAmountMode(false);
                sendInput(value + "\n");
            } else {
                submitWager();
            }
        }

        private void chooseNext(String choice) {
            setNextMode(false);
            if ("s".equals(choice)) {
                setActionMode(false);
                waitingForSearch = true;
                promptLabel.setText("Type the player name to search.");
                setAmountMode(true);
                sendInput("s\n");
            } else {
                promptLabel.setText("y".equals(choice) ? "Dealing the next hand…" : "Finishing game…");
                sendInput(choice + "\n");
            }
        }

        private void sendInput(String text) {
            try {
                if (inputWriter != null) {
                    inputWriter.write(text.getBytes(StandardCharsets.UTF_8));
                    inputWriter.flush();
                }
            } catch (IOException ex) {
                receiveText("Input error: " + ex.getMessage(), true);
            }
        }

        private void receiveText(String text, boolean complete) {
            SwingUtilities.invokeLater(() -> processOutput(text, complete));
        }

        private void awaitBoardReveal(String street) {
            CountDownLatch gate = new CountDownLatch(1);
            try {
                SwingUtilities.invokeAndWait(() -> {
                    boardRevealGate = gate;
                    setActionMode(false);
                    setNextMode(false);
                    setAmountMode(false);
                    revealStreetButton.setText("Reveal " + street);
                    revealStreetButton.setEnabled(true);
                    revealButtons.setVisible(true);
                    promptLabel.setForeground(new Color(255, 222, 155));
                    promptLabel.setBackground(new Color(31, 59, 50));
                    promptLabel.setText("All-in showdown · click when ready to reveal the " + street.toLowerCase(Locale.ROOT) + ".");
                    tableCanvas.repaint();
                });
                gate.await();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } catch (Exception ex) {
                throw new IllegalStateException("Could not wait for the community-card reveal.", ex);
            } finally {
                if (Thread.currentThread().isInterrupted()) {
                    SwingUtilities.invokeLater(() -> {
                        if (boardRevealGate == gate) boardRevealGate = null;
                        revealButtons.setVisible(false);
                        revealStreetButton.setEnabled(false);
                    });
                }
            }
        }

        private long botDecisionPauseMsAfterQueuedOutput() {
            final long[] pause = {MIN_BOT_PAUSE_MS};
            Runnable calculate = () -> {
                Seat actor = seats.get(currentActor);
                if (actor == null) return;
                int toCall = Math.max(0, currentBet - actor.roundBet);
                long delay = MIN_BOT_PAUSE_MS;
                if (toCall > 0) {
                    delay += 700;
                    double potOdds = toCall / (double) Math.max(1, pot + toCall);
                    if (potOdds >= 0.12 && potOdds <= 0.35) delay += 1200;
                    else if (potOdds > 0.35 && potOdds <= 0.55) delay += 700;
                    double stackPressure = toCall / (double) Math.max(1, actor.chips);
                    if (stackPressure >= 0.25) delay += 800;
                    if (stackPressure >= 0.55) delay += 900;
                } else if (!board.isEmpty()) {
                    delay += 500;
                }
                if (board.size() >= 3) delay += 350;
                if (board.size() >= 4) delay += 350;
                long activeOpponents = seats.values().stream()
                        .filter(seat -> !seat.human && !seat.name.equals(currentActor)
                                && !seat.status.contains("FOLDED") && !seat.status.contains("OUT"))
                        .count();
                delay += Math.min(700, activeOpponents * 200);
                pause[0] = Math.max(MIN_BOT_PAUSE_MS, Math.min(MAX_BOT_PAUSE_MS, delay));
            };
            try {
                if (SwingUtilities.isEventDispatchThread()) calculate.run();
                else SwingUtilities.invokeAndWait(calculate);
            } catch (Exception ignored) {
                return MIN_BOT_PAUSE_MS;
            }
            return pause[0];
        }

        private void processOutput(String text, boolean complete) {
            String line = text.trim();
            if (line.isEmpty()) return;
            if (shouldLog(line)) {
                activity.append(line + "\n");
                activity.setCaretPosition(activity.getDocument().getLength());
            }

            if (line.startsWith("Blinds posted:")) {
                Matcher blinds = BLINDS_PATTERN.matcher(line);
                if (blinds.matches()) {
                    currentSmallBlind = Integer.parseInt(blinds.group(1));
                    currentBigBlind = Integer.parseInt(blinds.group(2));
                }
                handNumber++;
                blindsLabel.setText("SIMULATED CHIPS ONLY  ·  " + currentSmallBlind + " / " + currentBigBlind
                        + " BLINDS" + (dynamicBlinds ? "  ·  LEVEL " + ((handNumber - 1) / handsPerBlindLevel + 1) : ""));
                board.clear();
                pot = 0;
                for (Seat seat : seats.values()) {
                    seat.cards.clear();
                    seat.status = seat.chips == 0 ? "OUT" : "";
                    seat.roundBet = 0;
                    seat.lastAction = "";
                    seat.winPercent = Double.NaN;
                    seat.equityPercent = Double.NaN;
                    seat.roles.clear();
                }
                winnerMessage = "";
                promptLabel.setForeground(Color.WHITE);
                promptLabel.setBackground(INK);
                tableCanvas.clearFlyingChips();
                showOpponentCards = false;
                stage = "PRE-FLOP";
                phaseLabel.setText("HAND " + handNumber + "  ·  " + stage);
                currentActor = "";
            } else if (line.startsWith("Dealer: ")) {
                role(line.substring("Dealer: ".length()), "D");
            } else if (line.startsWith("Small blind: ")) {
                String[] rolesText = line.substring("Small blind: ".length()).split(" \\| Big blind: ", 2);
                if (rolesText.length == 2) {
                    role(rolesText[0], "SB"); role(rolesText[1], "BB");
                    postBlindVisual(rolesText[0], currentSmallBlind);
                    postBlindVisual(rolesText[1], currentBigBlind);
                    currentBet = currentBigBlind;
                }
            } else if (line.startsWith("--- ") && line.endsWith(" ---")) {
                stage = line.substring(4, line.length() - 4);
                if ("SHOWDOWN".equals(stage)) showOpponentCards = true;
                for (Seat seat : seats.values()) seat.roundBet = 0;
                phaseLabel.setText("HAND " + handNumber + "  ·  " + stage);
            } else if (line.startsWith("Community cards:")) {
                board.clear();
                board.addAll(readCards(line.substring(line.indexOf(':') + 1)));
                stage = switch (board.size()) { case 0 -> "PRE-FLOP"; case 3 -> "FLOP"; case 4 -> "TURN"; default -> board.size() >= 5 ? "RIVER" : stage; };
                phaseLabel.setText("HAND " + handNumber + "  ·  " + stage);
            } else if (line.startsWith("Pot: ")) {
                Matcher matcher = Pattern.compile("Pot: (\\d+) \\| Bet to match: (\\d+)").matcher(line);
                if (matcher.find()) { pot = Integer.parseInt(matcher.group(1)); currentBet = Integer.parseInt(matcher.group(2)); }
            } else if (line.startsWith("Your cards:")) {
                Seat self = seats.get(playerName);
                if (self != null) self.cards = readCards(line.substring(line.indexOf(':') + 1));
            } else if (line.startsWith("Pot: ") && line.contains("Your chips:")) {
                Matcher matcher = Pattern.compile("Pot: (\\d+) \\| Your chips: (\\d+) \\| To call: (\\d+)").matcher(line);
                if (matcher.find()) {
                    pot = Integer.parseInt(matcher.group(1));
                    Seat self = seats.get(playerName);
                    if (self != null) self.chips = Integer.parseInt(matcher.group(2));
                    callAmount = Integer.parseInt(matcher.group(3));
                    callLabel.setText(Integer.toString(callAmount));
                }
            } else if (line.startsWith("Choose fold")) {
                currentActor = playerName;
                Seat self = seats.get(playerName);
                if (self != null) self.lastAction = "Your turn";
                showActionChoices(line);
            } else if (line.startsWith("Raise by how many chips?")) {
                if (raiseSubmittedWithAmount) {
                    raiseSubmittedWithAmount = false;
                } else {
                    Matcher matcher = RAISE_PROMPT_PATTERN.matcher(text);
                    if (matcher.matches()) minimumRaise = Integer.parseInt(matcher.group(1));
                    minRaiseLabel.setText(Integer.toString(minimumRaise));
                    waitingForRaiseAmount = true;
                    promptLabel.setText("Enter your raise amount (minimum " + minimumRaise + ").");
                    setAmountMode(true);
                }
            } else if (line.startsWith("Player name to search:")) {
                waitingForSearch = true;
                promptLabel.setText("Type the player name to search.");
                setAmountMode(true);
            } else if (line.startsWith("Next: ")) {
                setActionMode(false);
                setAmountMode(false);
                setNextMode(true);
                pot = 0;
                for (Seat seat : seats.values()) seat.roundBet = 0;
                phaseLabel.setText("HAND " + handNumber + " COMPLETE");
                promptLabel.setForeground(new Color(255, 222, 155));
                promptLabel.setBackground(new Color(31, 59, 50));
                promptLabel.setText(winnerMessage.isBlank() ? "Hand complete. Choose what to do next." : winnerMessage);
            } else if (line.startsWith("Game over:") || line.startsWith("Thanks for playing.")) {
                finished = true;
                setActionMode(false); setNextMode(false); setAmountMode(false);
                phaseLabel.setText("GAME OVER");
                promptLabel.setText(line);
            } else if (line.contains(" is thinking...")) {
                currentActor = line.substring(0, line.indexOf(" is thinking..."));
                Seat actor = seats.get(currentActor);
                if (actor != null) actor.lastAction = "Thinking…";
                promptLabel.setText(currentActor + " is thinking…");
                setActionMode(false);
            } else if (line.startsWith("Showdown odds:")) {
                Matcher odds = SHOWDOWN_ODDS_PATTERN.matcher(line);
                if (odds.matches()) {
                    Seat seat = seats.get(odds.group(1).trim());
                    if (seat != null) {
                        seat.winPercent = Double.parseDouble(odds.group(2));
                        seat.equityPercent = Double.parseDouble(odds.group(3));
                    }
                }
            } else if (line.contains(" has ") && line.contains(": [")) {
                int has = line.indexOf(" has ");
                int cardsAt = line.indexOf(": [", has);
                if (has > 0 && cardsAt > has) {
                    String name = line.substring(0, has);
                    Seat seat = seats.get(name);
                    if (seat != null) seat.cards = readCards(line.substring(cardsAt + 2));
                    showOpponentCards = true;
                }
            } else if (line.contains(" wins ") || line.contains(" split ")) {
                winnerMessage = line;
                promptLabel.setForeground(new Color(255, 222, 155));
                promptLabel.setBackground(new Color(31, 59, 50));
                promptLabel.setText("ROUND RESULT  ·  " + line);
            } else if (line.startsWith("Returned ") && line.contains(" unmatched chips to ")) {
                Matcher matcher = Pattern.compile("Returned (\\d+) unmatched chips to (.+)\\.").matcher(line);
                if (matcher.matches()) {
                    Seat seat = seats.get(matcher.group(2));
                    int amount = Integer.parseInt(matcher.group(1));
                    if (seat != null) seat.chips += amount;
                    pot = Math.max(0, pot - amount);
                }
            }

            parsePlayerAction(line);
            parseSeatLine(line);
            parseHumanToCall(line);
            if (!finished) updateStats();
            tableCanvas.repaint();
        }

        private boolean shouldLog(String line) {
            return line.startsWith("Blinds posted:") || line.startsWith("Dealer:")
                    || line.startsWith("Small blind:") || line.startsWith("--- ")
                    || line.startsWith("All remaining players are all-in")
                    || line.startsWith("No more betting is possible")
                    || line.startsWith("Community cards:") || line.startsWith("Showdown odds:")
                    || line.startsWith("Estimated showdown odds") || line.startsWith("Everyone else folded")
                    || line.startsWith("Game over:") || line.startsWith("Thanks for playing.")
                    || line.contains(" folds.") || line.contains(" checks.") || line.contains(" calls ")
                    || line.contains(" raises ") || line.contains("all-in") || line.contains(" wins ")
                    || line.contains(" split ") || (line.contains(" has ") && line.contains(": ["))
                    || line.startsWith("Returned ")
                    || line.startsWith("No player named") || line.contains(" simulated chips")
                    || line.contains("minimum raise") || line.contains("not enough chips")
                    || line.contains("raise rights") || line.contains("There is no bet to call")
                    || line.contains("There is a bet to call");
        }

        private void parsePlayerAction(String line) {
            for (Seat seat : seats.values()) {
                if (!line.startsWith(seat.name + " ")) continue;
                String action = line.substring(seat.name.length()).trim();
                String display = null;
                int contribution = 0;
                if (action.equals("folds.")) display = "Folds";
                else if (action.equals("checks.")) display = "Checks";
                else if (action.startsWith("calls all-in")) {
                    display = "Calls all-in";
                    Matcher amount = Pattern.compile("calls all-in for (\\d+)").matcher(action);
                    if (amount.find()) contribution = Integer.parseInt(amount.group(1));
                }
                else if (action.startsWith("calls ")) {
                    Matcher amount = Pattern.compile("calls (\\d+)").matcher(action);
                    if (amount.find()) contribution = Integer.parseInt(amount.group(1));
                    display = action.startsWith("calls ") ? "Calls " + contribution : "Calls";
                }
                else if (action.startsWith("raises by ")) {
                    Matcher matcher = Pattern.compile("raises by (\\d+) to (\\d+)").matcher(action);
                    if (matcher.find()) {
                        int target = Integer.parseInt(matcher.group(2));
                        contribution = Math.max(0, target - seat.roundBet);
                        display = "Raises to " + target;
                    } else display = "Raises";
                } else if (action.startsWith("goes all-in, raising by ")) {
                    Matcher matcher = Pattern.compile("raising by (\\d+) to (\\d+)").matcher(action);
                    if (matcher.find()) {
                        int target = Integer.parseInt(matcher.group(2));
                        contribution = Math.max(0, target - seat.roundBet);
                        display = "All-in to " + target;
                    } else display = "All-in";
                } else if (action.startsWith("makes a short all-in raise")) {
                    Matcher matcher = Pattern.compile("to (\\d+)").matcher(action);
                    if (matcher.find()) {
                        int target = Integer.parseInt(matcher.group(1));
                        contribution = Math.max(0, target - seat.roundBet);
                    }
                    display = "Short all-in";
                }
                if (display != null) {
                    seat.lastAction = display;
                    if (contribution > 0) {
                        seat.roundBet += contribution;
                        seat.chips = Math.max(0, seat.chips - contribution);
                        pot += contribution;
                        tableCanvas.animateContribution(seat.name, contribution);
                    }
                    break;
                }
            }
        }

        private void parseHumanToCall(String line) {
            if (!line.startsWith("Pot: ") || !line.contains("Your chips:")) return;
            Matcher matcher = Pattern.compile("Pot: (\\d+) \\| Your chips: (\\d+) \\| To call: (\\d+)").matcher(line);
            if (matcher.find()) {
                pot = Integer.parseInt(matcher.group(1));
                Seat self = seats.get(playerName);
                if (self != null) self.chips = Integer.parseInt(matcher.group(2));
                callAmount = Integer.parseInt(matcher.group(3));
                callLabel.setText(Integer.toString(callAmount));
            }
        }

        private void parseSeatLine(String line) {
            if (line.equals("Chip stacks:")) { readingStacks = true; return; }
            Matcher stack = STACK_PATTERN.matcher(line);
            if (stack.matches()) {
                Seat seat = seats.get(stack.group(1));
                if (seat != null) {
                    seat.chips = Integer.parseInt(stack.group(2));
                    String detail = stack.group(3) == null ? "" : stack.group(3);
                    seat.status = detail.toLowerCase(Locale.ROOT).contains("out of chips") ? "OUT" : detail;
                }
                return;
            }
            if (readingStacks) {
                Matcher plain = PLAIN_STACK_PATTERN.matcher(line);
                if (plain.matches()) {
                    Seat seat = seats.get(plain.group(1));
                    if (seat != null) {
                        seat.chips = Integer.parseInt(plain.group(2));
                        if (seat.chips == 0) seat.status = "OUT";
                    }
                } else readingStacks = false;
            }
            if (line.contains(" folds.")) updatePlayerStatus(line, "FOLDED");
            if (line.contains(" is out of chips")) updatePlayerStatus(line, "OUT");
            if (line.contains(" is ALL-IN") || line.contains(" is all-in") || line.contains("goes all-in")
                    || line.contains("short all-in")) updatePlayerStatus(line, "ALL-IN");
        }

        private void updatePlayerStatus(String line, String status) {
            for (Seat seat : seats.values()) {
                if (line.startsWith(seat.name + " ")) { seat.status = status; break; }
            }
        }

        private void role(String name, String role) {
            Seat seat = seats.get(name.trim());
            if (seat != null && !seat.roles.contains(role)) seat.roles.add(role);
        }

        private void postBlindVisual(String name, int blind) {
            Seat seat = seats.get(name.trim());
            if (seat == null) return;
            int contribution = Math.min(blind, seat.chips);
            seat.chips -= contribution;
            seat.roundBet += contribution;
            pot += contribution;
            tableCanvas.animateContribution(seat.name, contribution);
        }

        private List<CardFace> readCards(String text) {
            List<CardFace> result = new ArrayList<>();
            Matcher matcher = CARD_PATTERN.matcher(text);
            while (matcher.find()) result.add(new CardFace(matcher.group(1).toUpperCase(Locale.ROOT), matcher.group(2)));
            return result;
        }

        private void showActionChoices(String line) {
            setNextMode(false);
            foldButton.setEnabled(true);
            checkButton.setEnabled(line.contains("check"));
            callButton.setEnabled(line.contains("call"));
            callButton.setText(callAmount > 0 ? "Call " + callAmount : "Call");
            raiseButton.setEnabled(line.contains("raise"));
            raiseButton.setText(callAmount > 0 ? "Raise" : "Bet");
            allInButton.setEnabled(line.contains("all-in"));
            Seat self = seats.get(playerName);
            allInButton.setText(self == null ? "All-in" : "All-in " + self.chips);
            setActionMode(true);
            waitingForRaiseAmount = false;
            waitingForSearch = false;
            setAmountMode(raiseButton.isEnabled());
            promptLabel.setText(callAmount > 0 ? "Your turn — " + callAmount + " chips to call." : "Your turn — check or bet.");
        }

        private void updateStats() {
            potLabel.setText(Integer.toString(pot));
            betLabel.setText(Integer.toString(currentBet));
            callLabel.setText(Integer.toString(callAmount));
            minRaiseLabel.setText(Integer.toString(minimumRaise));
        }

        private void setActionMode(boolean enabled) { actionButtons.setVisible(enabled); actionButtons.setEnabled(enabled); }
        private void setNextMode(boolean enabled) { nextButtons.setVisible(enabled); nextButtons.setEnabled(enabled); }
        private void setAmountMode(boolean enabled) {
            amountRow.setVisible(enabled);
            amountField.setEnabled(enabled);
            boolean searchMode = enabled && waitingForSearch;
            quickSizeRow.setVisible(enabled && !searchMode && !waitingForRaiseAmount);
            sliderRow.setVisible(enabled && !searchMode && !waitingForRaiseAmount);
            sendAmountButton.setVisible(searchMode || (enabled && waitingForRaiseAmount));
            sendAmountButton.setEnabled(searchMode || (enabled && waitingForRaiseAmount));
            amountLabel.setText(searchMode ? "Player name" : waitingForRaiseAmount ? "Raise by" : "Raise to");
            if (enabled && !searchMode && !waitingForRaiseAmount) configureWagerControls();
            if (searchMode) amountField.setText("");
            if (enabled) amountField.requestFocusInWindow();
        }

        private static String stripStatus(String status) {
            return status == null ? "" : status.replace("[", "").replace("]", "");
        }

        private static final class Seat {
            final String name;
            final boolean human;
            int chips;
            int roundBet;
            double winPercent = Double.NaN;
            double equityPercent = Double.NaN;
            String status = "";
            String lastAction = "";
            final List<String> roles = new ArrayList<>();
            List<CardFace> cards = new ArrayList<>();
            Seat(String name, boolean human, int startingChips) {
                this.name = name; this.human = human; this.chips = startingChips;
            }
        }

        private static final class FlyingChip {
            final int startX;
            final int startY;
            final int amount;
            final List<ChipGroup> groups;
            final long startedAt;
            FlyingChip(int startX, int startY, int amount, List<ChipGroup> groups, long startedAt) {
                this.startX = startX; this.startY = startY; this.amount = amount;
                this.groups = groups; this.startedAt = startedAt;
            }
        }

        private record ChipGroup(int count, int denomination) { }

        private record CardFace(String rank, String suit) {
            Color color() { return suit.equalsIgnoreCase("Hearts") || suit.equalsIgnoreCase("Diamonds")
                    ? new Color(203, 65, 75) : new Color(30, 42, 53); }
            String symbol() { return switch (suit.toLowerCase(Locale.ROOT)) {
                case "hearts" -> "♥"; case "diamonds" -> "♦"; case "clubs" -> "♣"; default -> "♠";
            }; }
        }

        private final class TableCanvas extends JPanel {
            private final Map<String, Rectangle> seatBounds = new LinkedHashMap<>();
            private final List<FlyingChip> flyingChips = new ArrayList<>();
            TableCanvas() { setOpaque(true); setBackground(INK); setMinimumSize(new Dimension(680, 440)); }

            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int width = getWidth(), height = getHeight();
                int x = 28, y = 22, w = width - 56, h = height - 44;
                RoundRectangle2D table = new RoundRectangle2D.Double(x, y, w, h, 86, 86);
                g.setPaint(new GradientPaint(0, y, new Color(19, 105, 76), 0, y + h, new Color(10, 68, 54)));
                g.fill(table);
                g.setPaint(new GradientPaint(x, y, new Color(255, 255, 255, 16), x + w, y + h,
                        new Color(0, 0, 0, 28)));
                g.fill(new RoundRectangle2D.Double(x + 8, y + 8, w - 16, h - 16, 80, 80));
                g.setStroke(new BasicStroke(8)); g.setColor(new Color(94, 60, 39)); g.draw(table);
                g.setStroke(new BasicStroke(2)); g.setColor(new Color(101, 182, 131));
                g.draw(new RoundRectangle2D.Double(x + 14, y + 14, w - 28, h - 28, 72, 72));

                drawBoard(g, width / 2, height / 2 - 25);
                drawPot(g, width / 2, height / 2 + 82);
                drawSeats(g, x, y, w, h);
                drawFlyingChips(g, width / 2, height / 2 + 48);
                g.dispose();
            }

            void clearFlyingChips() { flyingChips.clear(); repaint(); }

            void animateContribution(String seatName, int amount) {
                Rectangle seat = seatBounds.get(seatName);
                int startX = seat == null ? getWidth() / 2 : seat.x + seat.width / 2;
                int startY = seat == null ? getHeight() / 2 : seat.y + seat.height / 2;
                flyingChips.add(new FlyingChip(startX, startY, amount, groupsFor(amount), System.currentTimeMillis()));
                if (chipAnimationTimer == null) {
                    chipAnimationTimer = new Timer(16, event -> {
                        long now = System.currentTimeMillis();
                        flyingChips.removeIf(chip -> now - chip.startedAt >= 620);
                        repaint();
                        if (flyingChips.isEmpty()) chipAnimationTimer.stop();
                    });
                }
                if (!chipAnimationTimer.isRunning()) chipAnimationTimer.start();
                repaint();
            }

            private void drawFlyingChips(Graphics2D g, int potX, int potY) {
                long now = System.currentTimeMillis();
                for (FlyingChip chip : flyingChips) {
                    double progress = Math.min(1.0, (now - chip.startedAt) / 620.0);
                    double eased = 1 - Math.pow(1 - progress, 3);
                    int x = (int) (chip.startX + (potX - chip.startX) * eased);
                    int y = (int) (chip.startY + (potY - chip.startY) * eased - Math.sin(progress * Math.PI) * 36);
                    int groupWidth = 27;
                    int stackX = x - chip.groups.size() * groupWidth / 2;
                    for (int i = 0; i < chip.groups.size(); i++) {
                        ChipGroup group = chip.groups.get(i);
                        int px = stackX + i * groupWidth;
                        int layers = Math.min(7, group.count());
                        for (int layer = 0; layer < layers; layer++) {
                            drawDetailedChip(g, px, y + 2 - layer * 4, 25,
                                    chipColor(group.denomination()), group.denomination());
                        }
                        g.setFont(new Font("Segoe UI", Font.BOLD, 8));
                        g.setColor(Color.WHITE);
                        drawCentered(g, group.count() + "×" + shortDenomination(group.denomination()), px + 12, y + 37);
                    }
                    g.setFont(new Font("Segoe UI", Font.BOLD, 11)); g.setColor(Color.WHITE);
                    String amountText = "+" + chip.amount;
                    drawCentered(g, amountText, x, y - 9);
                }
            }

            private void drawBoard(Graphics2D g, int centerX, int centerY) {
                String caption = "COMMUNITY CARDS";
                g.setFont(new Font("Segoe UI", Font.BOLD, 10));
                g.setColor(new Color(212, 230, 219));
                drawCentered(g, caption, centerX, centerY - 59);
                int cardW = 52, cardH = 72, gap = 9;
                int totalW = cardW * 5 + gap * 4;
                int start = centerX - totalW / 2;
                for (int i = 0; i < 5; i++) {
                    int cx = start + i * (cardW + gap);
                    if (i < board.size()) drawCard(g, board.get(i), cx, centerY - 48, cardW, cardH);
                    else drawCardSlot(g, cx, centerY - 48, cardW, cardH);
                }
            }

            private void drawPot(Graphics2D g, int cx, int cy) {
                int visiblePot = displayedPot();
                if (visiblePot > 0) drawPotStack(g, cx, cy - 74, visiblePot);
                int boxW = 222, boxH = 43;
                g.setColor(new Color(8, 42, 35, 210));
                g.fillRoundRect(cx - boxW / 2, cy - boxH / 2, boxW, boxH, 18, 18);
                g.setColor(new Color(135, 191, 152)); g.setStroke(new BasicStroke(1));
                g.drawRoundRect(cx - boxW / 2, cy - boxH / 2, boxW, boxH, 18, 18);
                g.setFont(new Font("Segoe UI", Font.BOLD, 13)); g.setColor(Color.WHITE);
                drawCentered(g, "POT  " + visiblePot + " chips", cx, cy + 2);
                if (visiblePot > 0) {
                    g.setFont(new Font("Segoe UI", Font.PLAIN, 8));
                    g.setColor(new Color(179, 211, 190));
                    drawCentered(g, chipBreakdown(visiblePot), cx, cy + 16);
                }
            }

            private int displayedPot() {
                long now = System.currentTimeMillis();
                double arriving = 0;
                for (FlyingChip chip : flyingChips) {
                    double progress = Math.min(1.0, (now - chip.startedAt) / 620.0);
                    arriving += chip.amount * progress;
                }
                return Math.max(0, Math.min(pot, (int) Math.round(arriving + Math.max(0, pot - flyingChips.stream().mapToInt(chip -> chip.amount).sum()))));
            }

            private void drawPotStack(Graphics2D g, int cx, int top, int amount) {
                int[] values = {100, 50, 20, 10, 1};
                List<Integer> denominations = new ArrayList<>();
                List<Integer> counts = new ArrayList<>();
                int remaining = amount;
                for (int value : values) {
                    int count = remaining / value;
                    if (count > 0) { denominations.add(value); counts.add(count); remaining %= value; }
                }
                int groupWidth = 34;
                int start = cx - denominations.size() * groupWidth / 2;
                for (int i = 0; i < denominations.size(); i++) {
                    int count = counts.get(i), x = start + i * groupWidth;
                    int visibleLayers = Math.min(8, count);
                    for (int layer = 0; layer < visibleLayers; layer++) {
                        int chipY = top + 25 - layer * 4;
                        drawDetailedChip(g, x, chipY, 30, chipColor(denominations.get(i)), denominations.get(i));
                    }
                }
            }

            private List<ChipGroup> groupsFor(int amount) {
                int[] values = {100, 50, 20, 10, 1};
                List<ChipGroup> groups = new ArrayList<>();
                int remaining = amount;
                for (int value : values) {
                    int count = remaining / value;
                    if (count > 0) { groups.add(new ChipGroup(count, value)); remaining %= value; }
                }
                return groups;
            }

            private Color chipColor(int denomination) {
                return switch (denomination) {
                    case 1000 -> new Color(120, 83, 168);
                    case 500 -> new Color(62, 117, 192);
                    case 100 -> new Color(208, 73, 82);
                    case 50 -> new Color(55, 142, 112);
                    case 20 -> new Color(224, 179, 85);
                    case 10 -> new Color(72, 151, 185);
                    case 5 -> new Color(194, 119, 74);
                    default -> new Color(178, 188, 195);
                };
            }

            private String shortDenomination(int denomination) {
                return denomination >= 1000 ? "1k" : Integer.toString(denomination);
            }

            private void drawSeats(Graphics2D g, int x, int y, int w, int h) {
                List<Seat> opponents = seats.values().stream().filter(seat -> !seat.human).toList();
                int podW = Math.min(190, Math.max(124, w / (opponents.size() + 1)));
                int podH = 126;
                int humanX = x + w / 2 - podW / 2;
                int humanY = y + h - podH - 16;
                drawSeat(g, seats.get(playerName), humanX, humanY, podW, podH, true);
                for (int i = 0; i < opponents.size(); i++) {
                    double angle = Math.toRadians(150 + 240.0 * (i + 0.5) / opponents.size());
                    int cx = x + w / 2 + (int) (Math.cos(angle) * w * 0.39);
                    int cy = y + h / 2 + (int) (Math.sin(angle) * h * 0.32);
                    int seatX = Math.max(x + 14, Math.min(x + w - podW - 14, cx - podW / 2));
                    int seatY = Math.max(y + 64, cy - podH / 2);
                    drawSeat(g, opponents.get(i), seatX, seatY, podW, podH, false);
                }
            }

            private void drawSeat(Graphics2D g, Seat seat, int x, int y, int w, int h, boolean selected) {
                if (seat == null) return;
                seatBounds.put(seat.name, new Rectangle(x, y, w, h));
                boolean folded = "FOLDED".equalsIgnoreCase(stripStatus(seat.status));
                boolean out = "OUT".equalsIgnoreCase(stripStatus(seat.status))
                        || stripStatus(seat.status).toLowerCase(Locale.ROOT).contains("out of chips");
                Color fill = out ? new Color(74, 34, 41)
                        : folded ? new Color(55, 60, 64)
                        : selected ? new Color(35, 56, 67) : new Color(20, 43, 44);
                g.setColor(fill); g.fillRoundRect(x, y, w, h, 18, 18);
                g.setStroke(new BasicStroke(selected || seat.name.equals(currentActor) ? 2.6f : 1.2f));
                g.setColor(out ? new Color(210, 87, 96)
                        : folded ? new Color(120, 126, 130)
                        : seat.name.equals(currentActor) ? GOLD : selected ? new Color(111, 185, 150) : new Color(92, 136, 114));
                g.drawRoundRect(x, y, w, h, 18, 18);
                g.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g.setColor(out ? new Color(255, 205, 207) : folded ? new Color(177, 181, 184) : Color.WHITE);
                drawFitText(g, seat.name, x + 12, y + 20, w - 24);
                g.setFont(new Font("Segoe UI", Font.BOLD, 11));
                g.setColor(out ? new Color(244, 157, 163) : folded ? new Color(158, 164, 168) : new Color(225, 231, 229));
                drawFitText(g, String.format(Locale.ROOT, "%,d chips", seat.chips), x + 12, y + 41, w - 24);
                g.setFont(new Font("Segoe UI", Font.BOLD, 10));
                g.setColor(folded ? new Color(145, 150, 154)
                        : seat.lastAction.equals("Thinking…") ? new Color(145, 210, 190) : new Color(236, 204, 146));
                if (!seat.lastAction.isBlank()) drawFitText(g, seat.lastAction, x + 12, y + 56, w - 24);
                g.setFont(new Font("Segoe UI", Font.PLAIN, 8));
                g.setColor(new Color(202, 222, 211));
                drawFitText(g, chipBreakdown(seat.chips), x + 12, y + 66, w - 24);
                if (!Double.isNaN(seat.winPercent)) {
                    g.setFont(new Font("Segoe UI", Font.BOLD, 8));
                    g.setColor(new Color(143, 225, 184));
                    String odds = String.format(Locale.ROOT, "Win %.1f%% · Equity %.1f%%",
                            seat.winPercent, seat.equityPercent);
                    drawFitText(g, odds, x + 12, y + 80, Math.max(44, w - 76));
                }
                drawSeatChipStack(g, seat.chips, x, y, w, h, folded || out);
                String tags = String.join(" · ", seat.roles);
                if (!seat.status.isBlank()) tags += (tags.isBlank() ? "" : " · ") + stripStatus(seat.status).toUpperCase(Locale.ROOT);
                if (!tags.isBlank()) {
                    g.setFont(new Font("Segoe UI", Font.BOLD, 9));
                    g.setColor(out ? new Color(255, 143, 151) : folded ? new Color(162, 168, 171) : GOLD);
                    drawFitText(g, tags, x + 12, y + h - 4, w - 24);
                }
                if (seat.human || showOpponentCards) {
                    int cardY = y - 43;
                    if (seat.cards.size() >= 2) {
                        drawCard(g, seat.cards.get(0), x + w - 78, cardY, 34, 48);
                        drawCard(g, seat.cards.get(1), x + w - 39, cardY, 34, 48);
                    } else if (!seat.human) {
                        drawCardBack(g, x + w - 72, cardY, 31, 44);
                        drawCardBack(g, x + w - 36, cardY, 31, 44);
                    }
                } else {
                    drawCardBack(g, x + w - 72, y - 43, 31, 44);
                    drawCardBack(g, x + w - 36, y - 43, 31, 44);
                }
            }

            private void drawSeatChipStack(Graphics2D g, int amount, int x, int y, int w, int h, boolean dimmed) {
                if (amount <= 0) return;
                List<ChipGroup> groups = groupsFor(amount);
                int size = 19;
                int pitchX = 18;
                int stackWidth = groups.size() * pitchX - 2;
                int startX = x + w - stackWidth - 8;
                int baseY = y + h - 46;
                for (int i = 0; i < groups.size(); i++) {
                    ChipGroup group = groups.get(i);
                    int visibleLayers = Math.min(10, group.count());
                    int chipX = startX + i * pitchX;
                    for (int layer = 0; layer < visibleLayers; layer++) {
                        int chipY = baseY + 14 - layer * 3;
                        drawDetailedChip(g, chipX, chipY, size,
                                dimmed ? new Color(111, 112, 116) : chipColor(group.denomination()), group.denomination());
                    }
                }
            }

            private void drawFitText(Graphics2D g, String text, int x, int baseline, int maxWidth) {
                if (text == null || text.isBlank() || maxWidth <= 0) return;
                FontMetrics metrics = g.getFontMetrics();
                String fitted = text;
                while (metrics.stringWidth(fitted) > maxWidth && fitted.length() > 2) {
                    fitted = fitted.substring(0, fitted.length() - 2) + "…";
                }
                g.drawString(fitted, x, baseline);
            }

            private void drawDetailedChip(Graphics2D g, int x, int y, int size, Color color, int denomination) {
                g.setColor(new Color(0, 0, 0, 75));
                g.fillOval(x + 2, y + 3, size, size);
                g.setColor(color);
                g.fillOval(x, y, size, size - 3);
                g.setStroke(new BasicStroke(1.3f));
                g.setColor(new Color(255, 242, 211));
                g.drawOval(x, y, size, size - 3);
                g.drawOval(x + 4, y + 3, size - 8, size - 9);
                for (int mark = 0; mark < 8; mark++) {
                    double angle = mark * Math.PI / 4;
                    int mx = x + size / 2 + (int) (Math.cos(angle) * size * .36);
                    int my = y + (size - 3) / 2 + (int) (Math.sin(angle) * size * .31);
                    g.fillOval(mx - 1, my - 1, 3, 3);
                }
                String label = denomination >= 1000 ? "1k" : Integer.toString(denomination);
                g.setFont(new Font("Segoe UI", Font.BOLD, 7));
                g.setColor(Color.WHITE);
                drawCentered(g, label, x + size / 2, y + size / 2 + 2);
            }

            private String chipBreakdown(int amount) {
                if (amount <= 0) return "0";
                int remaining = amount;
                int[] values = {100, 50, 20, 10, 1};
                List<String> parts = new ArrayList<>();
                for (int value : values) {
                    int count = remaining / value;
                    if (count > 0) {
                        parts.add(count + "×" + value);
                        remaining %= value;
                    }
                }
                return String.join(" ", parts);
            }

            private void drawCard(Graphics2D g, CardFace card, int x, int y, int w, int h) {
                g.setColor(new Color(0, 0, 0, 45)); g.fillRoundRect(x + 2, y + 3, w, h, 8, 8);
                g.setColor(new Color(250, 249, 244)); g.fillRoundRect(x, y, w, h, 8, 8);
                g.setColor(new Color(206, 213, 216)); g.setStroke(new BasicStroke(1));
                g.drawRoundRect(x, y, w, h, 8, 8);
                g.setColor(card.color());
                g.setFont(new Font("Segoe UI", Font.BOLD, Math.max(13, w / 3)));
                g.drawString(card.rank, x + 5, y + 18);
                g.setFont(new Font("Segoe UI Symbol", Font.PLAIN, Math.max(14, w / 3)));
                g.drawString(card.symbol(), x + 5, y + h - 7);
            }

            private void drawCardSlot(Graphics2D g, int x, int y, int w, int h) {
                g.setColor(new Color(229, 239, 231, 35));
                g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10, new float[]{5, 5}, 0));
                g.drawRoundRect(x, y, w, h, 8, 8);
            }

            private void drawCardBack(Graphics2D g, int x, int y, int w, int h) {
                g.setColor(new Color(10, 29, 54)); g.fillRoundRect(x, y, w, h, 7, 7);
                g.setColor(GOLD); g.setStroke(new BasicStroke(1.1f)); g.drawRoundRect(x, y, w, h, 7, 7);
                g.setColor(new Color(45, 79, 107));
                for (int offset = -h; offset < w; offset += 9) g.drawLine(x + offset, y + h, x + offset + h, y);
            }

            private void drawCentered(Graphics2D g, String text, int cx, int y) {
                FontMetrics fm = g.getFontMetrics();
                g.drawString(text, cx - fm.stringWidth(text) / 2, y);
            }
        }
    }

    private static final class GameOutputBridge extends OutputStream {
        private final PokerTableFrame frame;
        private final ByteArrayOutputStream pending = new ByteArrayOutputStream();
        GameOutputBridge(PokerTableFrame frame) { this.frame = frame; }

        @Override public synchronized void write(int value) {
            int b = value & 0xff;
            if (b == '\r') return;
            if (b == '\n') { publish(true); return; }
            pending.write(b);
            String text = pending.toString(StandardCharsets.UTF_8);
            if (isPrompt(text)) publish(false);
        }

        @Override public synchronized void write(byte[] bytes, int offset, int length) {
            for (int i = 0; i < length; i++) write(bytes[offset + i]);
        }

        @Override public synchronized void flush() {
            if (pending.size() > 0 && isPrompt(pending.toString(StandardCharsets.UTF_8))) publish(false);
        }

        private boolean isPrompt(String text) {
            return text.equals("Enter your player name: ")
                    || text.startsWith("Players at the table, including you") && text.endsWith(": ")
                    || text.startsWith("Choose fold") && text.endsWith(": ")
                    || PokerTableFrame.RAISE_PROMPT_PATTERN.matcher(text).matches()
                    || text.equals("Player name to search: ")
                    || text.equals("Next: (y) play another hand, (s) search a player, (n) quit: ");
        }

        private void publish(boolean complete) {
            String text = pending.toString(StandardCharsets.UTF_8);
            pending.reset();
            frame.receiveText(text, complete);
            if (complete && text.endsWith(" is thinking...")) {
                try { Thread.sleep(frame.botDecisionPauseMsAfterQueuedOutput()); }
                catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
            }
        }
    }
}
