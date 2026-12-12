package com.minefield.view;

import java.awt.*;
import java.awt.geom.Line2D;
import java.text.NumberFormat;
import java.util.List;
import javax.swing.*;

/** Biểu đồ Java2D cuộn ngang, dùng màu nền và chữ của Look and Feel hiện tại. */
final class StatisticsChart extends JComponent {
    private static final long serialVersionUID=1L;
    private static final int LEFT=72, STEP=86;
    private static final Color[] DARK={new Color(117,174,245),new Color(92,203,161),new Color(255,174,105)};
    private static final Color[] LIGHT={new Color(43,103,181),new Color(27,126,83),new Color(183,92,32)};
    private static final Color[] DUSK_DARK={new Color(255,178,136),new Color(235,155,216),new Color(163,209,241)};
    private static final Color[] DUSK_LIGHT={new Color(157,72,38),new Color(138,46,109),new Color(43,97,148)};
    record Series(String name,List<? extends Number> values) {}
    record Data(List<String> labels,List<Series> series,boolean lines,double scale,String unit) {}
    private final String empty;
    private final NumberFormat numbers;
    private Data data;
    private double maximum;

    StatisticsChart(String empty,NumberFormat numbers) {
        this.empty=empty;
        this.numbers=numbers;
        setOpaque(true);
        setToolTipText("");
    }

    void display(Data value) {
        data=value;
        maximum=Math.max(value.scale(),value.series().stream().flatMap(s->s.values().stream())
                .filter(java.util.Objects::nonNull).mapToDouble(Number::doubleValue).max().orElse(0));
        setPreferredSize(new Dimension(Math.max(560,LEFT+STEP*value.labels().size()+28),240));
        getAccessibleContext().setAccessibleDescription(value.series().stream().map(Series::name).toList().toString());
        revalidate();
        repaint();
    }

    @Override public javax.accessibility.AccessibleContext getAccessibleContext() {
        if (accessibleContext==null) accessibleContext=new AccessibleJComponent() {
            private static final long serialVersionUID=1L;
        };
        return accessibleContext;
    }

    @Override protected void paintComponent(Graphics graphics) {
        var g=(Graphics2D)graphics.create();
        try {
            Color bg=UIManager.getColor("Table.background"), fg=UIManager.getColor("Table.foreground");
            g.setColor(bg);
            g.fillRect(0,0,getWidth(),getHeight());
            g.setColor(fg);
            if (data==null || data.labels().isEmpty()) {
                g.drawString(empty,20,42);
                return;
            }
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            Color[] colors = GameStyle.dusk() ? (GameStyle.light() ? DUSK_LIGHT : DUSK_DARK)
                    : (GameStyle.light() ? LIGHT : DARK);
            int top=37,bottom=getHeight()-38;
            if (bottom<=top) return;
            int x=14;
            for (int i=0;i<data.series().size();i++) {
                g.setColor(colors[i%colors.length]);
                g.fillRoundRect(x,14,10,10,3,3);
                g.setColor(fg);
                String label=data.series().get(i).name();
                g.drawString(label,x+16,23);
                x+=g.getFontMetrics().stringWidth(label)+38;
            }
            int divisions=data.unit().isEmpty() && maximum>=1 && maximum<4?(int)maximum:4;
            for (int tick=0;tick<=divisions;tick++) {
                int y=bottom-(bottom-top)*tick/divisions;
                g.setColor(new Color(fg.getRed(),fg.getGreen(),fg.getBlue(),55));
                g.drawLine(LEFT,y,getWidth()-14,y);
                g.setColor(fg);
                g.drawString(numbers.format(maximum*tick/divisions)+" "+data.unit(),7,y+4);
            }
            Rectangle clip=g.getClipBounds();
            if (clip==null) clip=new Rectangle(0,0,getWidth(),getHeight());
            int step=spacing();
            int from=Math.max(0,(clip.x-LEFT)/step-1);
            int to=Math.min(data.labels().size(),(clip.x+clip.width-LEFT)/step+2);
            for (int i=from;i<to;i++) {
                int center=LEFT+i*step+step/2;
                String label=data.labels().get(i);
                g.setColor(fg);
                g.drawString(label,center-g.getFontMetrics().stringWidth(label)/2,bottom+19);
                for (int j=0;j<data.series().size();j++) {
                    var values=data.series().get(j).values();
                    if (values.get(i)==null) continue;
                    int y=ordinate(values.get(i),top,bottom);
                    g.setColor(colors[j%colors.length]);
                    if (data.lines()) {
                        g.fillOval(center-3,y-3,6,6);
                        if (i>0 && values.get(i-1)!=null)
                            g.draw(new Line2D.Double(center-step,ordinate(values.get(i-1),top,bottom),center,y));
                    } else if (y<bottom) {
                        int width=44/data.series().size();
                        g.fillRoundRect(center - 22 + j * width, y, width - 2, bottom - y, 4, 4);
                    }
                }
            }
        } finally { g.dispose(); }
    }

    private int ordinate(Number value,int top,int bottom) {
        return bottom-(int)((bottom-top)*value.doubleValue()/Math.max(1e-9,maximum));
    }

    private int spacing() {
        return Math.max(STEP,(getWidth()-LEFT-28)/Math.max(1,data.labels().size()));
    }

    @Override public String getToolTipText(java.awt.event.MouseEvent event) {
        if (data==null || event.getX()<LEFT) return null;
        int index=(event.getX()-LEFT)/spacing();
        if (index>=data.labels().size()) return null;
        var labels=new java.util.ArrayList<String>();
        labels.add(data.labels().get(index));
        for (var series:data.series()) {
            var value=series.values().get(index);
            if (value!=null) labels.add(series.name()+" "+numbers.format(value)+" "+data.unit());
        }
        return String.join(" · ",labels);
    }
}
