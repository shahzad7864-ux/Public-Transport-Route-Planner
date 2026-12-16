package com.routeplanner.ui;

import com.routeplanner.*;
import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

public final class GuiMain {
    private final JFrame frame = new JFrame("Public Transport Route Planner");
    private final DashboardBackdrop root = new DashboardBackdrop();
    private final GraphPanel canvas;
    private final ResultPanel insights = new ResultPanel();
    private final JLabel status = Ocean.label("Ready", 14, false);
    private final JLabel network = Ocean.label("",14,true);
    private final ControlPanel controls;
    private final Timer playback = new Timer(550, e -> advance(1));
    private TransportGraph graph;
    private SwingWorker<?,?> worker;
    private Run run;
    private int index;

    private record Run(QueryMode mode, String source, String destination,
                       List<RoutePlanner.Step> steps, QueryPresenter.FormattedQueryOutcome outcome) {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> createFrame(SampleNetwork.createDefaultGraph()).setVisible(true));
    }

    public static JFrame createFrame(TransportGraph graph) { return new GuiMain(graph).frame; }

    private GuiMain(TransportGraph initial) {
        frame.setUndecorated(true);
        frame.getRootPane().setWindowDecorationStyle(JRootPane.NONE);
        graph = initial;
        canvas = new GraphPanel(graph);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.getRootPane().putClientProperty("theme",DashboardTheme.saved());
        root.setBackground(Ocean.DEEP);
        root.setBorder(BorderFactory.createEmptyBorder(0,0,10,0));
        frame.setContentPane(root);
        controls = new ControlPanel(graph, () -> query(false,false), () -> query(true,false),
                () -> query(false,true), this::reset, this::edit, () -> load(SampleNetwork.createDefaultGraph()));
        JPanel north = transparent(new BorderLayout(0,8));
        controls.onEndpointChange(() -> canvas.endpoints(controls.getSelectedSource(),controls.getSelectedDestination()));
        north.add(header(),BorderLayout.NORTH);
        JPanel inset = transparent(new BorderLayout());
        inset.setBorder(BorderFactory.createEmptyBorder(0,16,0,16));
        inset.add(controls);
        north.add(inset);
        root.add(north,BorderLayout.NORTH);

        Ocean.Glass map = new Ocean.Glass();
        map.setLayout(new BorderLayout());
        map.setBorder(BorderFactory.createEmptyBorder(12,12,8,12));
        JPanel title = transparent(new BorderLayout());
        title.add(Ocean.label("Network Visualization",20,true));
        JPanel view = transparent(new FlowLayout(FlowLayout.RIGHT,4,0));
        button(view,"-","Zoom out",() -> canvas.zoom(.84));
        button(view,"+","Zoom in",() -> canvas.zoom(1.19));
        button(view,"Fit","Fit network to canvas",() -> canvas.fit());
        title.add(view,BorderLayout.EAST);
        map.add(title,BorderLayout.NORTH);
        JScrollPane viewport = new JScrollPane(canvas);
        viewport.setBorder(null);
        viewport.getViewport().setBackground(Ocean.DEEP);
        map.add(viewport);
        button(view,"Reset view","Restore default zoom",() -> canvas.zoom(0));
        JPanel player = transparent(new FlowLayout(FlowLayout.LEFT,4,2));
        button(player,"Play","Play or resume",this::play);
        button(player,"Pause","Pause playback",playback::stop);
        button(player,"Previous","Previous step",() -> manual(-1));
        button(player,"Next","Next step",() -> manual(1));
        button(player,"Restart","Restart playback",() -> { if (run != null) { playback.stop(); index=-1; play(); } });
        JComboBox<String> speed = new StationCombo<>(new String[]{"0.5x","1x","1.5x","2x","4x"});
        speed.setSelectedIndex(1);
        speed.getAccessibleContext().setAccessibleName("Playback speed");
        speed.addActionListener(e -> playback.setDelay(new int[]{1100,550,367,275,138}[speed.getSelectedIndex()]));
        player.add(speed);
        map.add(player,BorderLayout.SOUTH);
        map.setMinimumSize(new Dimension(250,160));
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,map,insights);
        split.setOpaque(false);
        split.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
                return new javax.swing.plaf.basic.BasicSplitPaneDivider(this) {
                    public void paint(Graphics g) { }
                };
            }
        });
        Ocean.styleScroll(viewport);
        split.setResizeWeight(.74);
        split.setDividerSize(6);
        split.setBorder(null);
        JPanel body = transparent(new BorderLayout());
        body.setBorder(BorderFactory.createEmptyBorder(0,16,0,16));
        body.add(split);
        root.add(body);
        status.setBorder(BorderFactory.createEmptyBorder(0,16,0,16));
        root.add(status,BorderLayout.SOUTH);
        frame.setSize(1300,810);
        Dimension screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().getSize();
        frame.setMinimumSize(new Dimension(Math.min(920,screen.width),Math.min(540,screen.height)));
        frame.setSize(Math.min(1300,screen.width),Math.min(810,screen.height));
        frame.setLocationRelativeTo(null);
        split.setDividerLocation((int)((frame.getWidth()-38)*.74));
        frame.addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosed(java.awt.event.WindowEvent e) { interrupt(); }
        });
        frame.addWindowStateListener(e -> updateMotion());
        load(initial);
    }

    private JPanel header() {
        JPanel panel = new Ocean.Glass();
        panel.setLayout(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(3,8,6,8));
        JPanel names = transparent(new GridLayout(2,1));
        names.add(Ocean.label("Public Transport Route Planner",32,true));
        names.add(Ocean.label("Intelligent Network & Route Visualization",16,false));
        JLabel logo = new JLabel(new TransitIcon("Network",Ocean.BLUE,44));
        logo.setBorder(BorderFactory.createEmptyBorder(0,0,0,14));
        panel.add(logo,BorderLayout.WEST);
        panel.add(names);
        JPanel tools = transparent(new FlowLayout(FlowLayout.RIGHT,12,12));
        tools.add(network);
        JComboBox<DashboardTheme> themes = new StationCombo<>(DashboardTheme.values());
        themes.setSelectedItem(DashboardTheme.of(root));
        themes.getAccessibleContext().setAccessibleName("Theme");
        themes.addActionListener(e -> root.select((DashboardTheme)themes.getSelectedItem()));
        tools.add(themes);
        JCheckBox motion = new JCheckBox("Reduced motion");
        motion.setOpaque(false);
        motion.setForeground(Ocean.TEXT);
        motion.addActionListener(e -> {
            frame.getRootPane().putClientProperty("reducedMotion",motion.isSelected());
            updateMotion();
        });
        JPopupMenu settings = new JPopupMenu();
        motion.setOpaque(true);
        motion.setBackground(Ocean.NAVY);
        settings.add(motion);
        JButton gear = Ocean.button("",false);
        gear.setToolTipText("Settings");
        gear.getAccessibleContext().setAccessibleName("Settings");
        gear.setIcon(new TransitIcon("Settings",Ocean.TEXT,20));
        gear.addActionListener(e -> settings.show(gear,0,gear.getHeight()));
        tools.add(gear);
        panel.add(tools,BorderLayout.EAST);
        new WindowControls(frame, panel, tools);
        return panel;
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel p = new JPanel(layout); p.setOpaque(false); return p;
    }

    private static void button(JPanel panel,String name,String hint,Runnable action) {
        JButton b = Ocean.button(name,false);
        Color accent = switch(name) {
            case "Play" -> Ocean.GREEN;
            case "Pause","Restart" -> Ocean.BLUE;
            case "Previous" -> DashboardTheme.VIOLET;
            case "Next" -> DashboardTheme.MINT;
            default -> null;
        };
        if (accent!=null) b.setIcon(new TransitIcon(name,accent,15));
        b.setToolTipText(hint);
        b.addActionListener(e -> action.run());
        panel.add(b);
    }

    private void updateMotion() {
        boolean enabled=Ocean.motion(root) && (frame.getExtendedState() & Frame.ICONIFIED)==0;
        canvas.setMotion(enabled);
        root.setAnimated(enabled);
    }

    private void interrupt() {
        playback.stop();
        if (worker != null) worker.cancel(true);
        worker = null;
        run = null;
        canvas.finalRoute(false);
        canvas.setDistances(Map.of());
    }

    private void reset() {
        interrupt();
        controls.resetSelections();
        canvas.zoom(0);
        canvas.setHighlight(GraphHighlight.none());
        insights.clearResult();
        status.setText("Ready");
    }

    private void load(TransportGraph next) {
        graph = next;
        reset();
        controls.setStops(next.getStops());
        canvas.setGraph(next);
        network.setText(next.getStopCount()+" stops  /  "+next.getDirectedEdgeCount()+" connections");
    }

    private void edit() {
        playback.stop();
        TransportGraph edited = NetworkEditorDialog.showDialog(frame,graph);
        if (edited != null) load(edited);
    }

    private void query(boolean compare, boolean animate) {
        interrupt();
        if (controls.getSelectedSource()==null || controls.getSelectedDestination()==null) return;
        var source = controls.getSelectedSource().getId();
        var dest = controls.getSelectedDestination().getId();
        var mode = controls.getSelectedMode();
        var snapshot = graph;
        status.setText("Calculating...");
        worker = new SwingWorker<Run,Void>() {
            protected Run doInBackground() {
                List<RoutePlanner.Step> steps = new ArrayList<>();
                var planner = new RoutePlanner(snapshot, step -> {
                    if (isCancelled()) throw new CancellationException();
                    steps.add(step);
                });
                var result = compare ? QueryPresenter.compareBfsAndDijkstra(planner,source,dest)
                        : QueryPresenter.execute(planner,mode,source,dest);
                return new Run(mode,source,dest,steps,result);
            }
            protected void done() {
                if (worker != this || isCancelled()) return;
                try {
                    run = get();
                    index = run.steps().size();
                    if (!animate || compare) finish();
                    if (compare) run = null;
                    else if (animate) { index=-1; play(); }
                } catch (ExecutionException ex) { status.setText(ex.getCause().getMessage()); }
                catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
            }
        };
        worker.execute();
    }

    private void finish() {
        var out = run.outcome();
        insights.showRun(out,run.mode(),run.steps());
        canvas.finalRoute(out.routeResult()!=null && out.routeResult().isFound() && out.secondaryRouteResult()==null);
        if (out.routeResult()!=null && out.secondaryRouteResult()==null) canvas.route(out.routeResult().getSelectedEdges());
        canvas.setDistances(Map.of());
        if (out.secondaryRouteResult()!=null)
            canvas.setHighlight(GraphHighlight.forComparison(out.routeResult(),out.secondaryRouteResult()));
        else if (out.routeResult()!=null)
            canvas.setHighlight(GraphHighlight.forRoute(run.mode(),out.routeResult(),out.routeResult().getLinkCount()));
        else {
            canvas.setHighlight(GraphHighlight.forReachability(out.reachabilityResult(),run.steps().size()));
            if (out.reachabilityResult().isDestinationReachable()) {
                canvas.finalRoute(true);
                canvas.route(DfsDiscovery.path(run.steps(),out.reachabilityResult()));
            }
        }
        status.setText(out.summaryBanner());
    }

    private void play() {
        if (playback.isRunning()) return;
        if (run == null) { query(false,true); return; }
        if (index >= run.steps().size()) index=-1;
        advance(1);
        if (index < run.steps().size()) playback.start();
    }

    private void manual(int delta) { playback.stop(); advance(delta); }

    private void advance(int delta) {
        if (run == null) return;
        index = Math.max(0,Math.min(run.steps().size(),index+delta));
        if (index == run.steps().size()) { playback.stop(); finish(); return; }
        canvas.finalRoute(false);
        var step = run.steps().get(index);
        insights.showStep(run.mode(),step,index,run.steps().size());
        canvas.setHighlight(GraphHighlight.traversal(run.mode(),run.steps(),index,run.source(),run.destination()));
        canvas.setDistances(step.values());
        canvas.showStep(run.steps(),index);
        status.setText((index+1)+" / "+run.steps().size()+"     "+step.action()+" "+step.current()+"     "+step.frontier());
    }
}
