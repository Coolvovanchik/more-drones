package sahed.ui;

import arc.graphics.Color;
import arc.graphics.Texture;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.graphics.g2d.TextureRegion;
import arc.input.KeyCode;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.scene.Element;
import arc.scene.event.InputEvent;
import arc.scene.event.InputListener;
import arc.scene.event.Touchable;
import arc.struct.Seq;
import mindustry.graphics.Drawf;
import mindustry.graphics.Pal;

import static mindustry.Vars.*;

/**
 * Full-sector minimap used inside a block configuration.
 * Tap adds a route point; drag pans, pinch or the +/- buttons zoom
 * (the mouse wheel is left to the camera).
 */
public class RouteMap extends Element{
    public static final int maxPoints = 8;
    private static final float maxZoom = 8f;

    /** Any block that keeps a route in world coordinates and can save it. */
    public interface RouteHost{
        Seq<Vec2> route();

        void routeChanged(Vec2[] points);

        /** Optional: blocks that need an explicit confirmation override this. */
        default void confirmRoute(){}

        default boolean canConfirm(){
            return false;
        }

        float hostX();

        float hostY();

        /** Points to draw when showing the path; defaults to the editable route. */
        default Seq<Vec2> previewRoute(){
            return route();
        }

        /** World position of the linked destination, or NaN when there is none. */
        default float destX(){
            return Float.NaN;
        }

        default float destY(){
            return Float.NaN;
        }

        /** World position of a drone that is currently flying, or NaN when it is parked. */
        default float droneX(){
            return Float.NaN;
        }

        default float droneY(){
            return Float.NaN;
        }
    }

    private final RouteHost host;
    private final TextureRegion view = new TextureRegion();
    private final Vec2[] touches = {new Vec2(), new Vec2()};
    private final boolean[] touched = new boolean[2];

    /** View state: top-left corner in normalized world coordinates (0..1, y up). */
    private float zoom = 1f, x0 = 0f, y0 = 0f;
    private float pinchDist, downX, downY;

    public RouteMap(RouteHost host){
        this.host = host;
        touchable = Touchable.enabled;

        addListener(new InputListener(){
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, KeyCode button){
                if(pointer > 1) return false;
                touched[pointer] = true;
                touches[pointer].set(x, y);
                if(pointer == 0){
                    downX = x;
                    downY = y;
                }
                if(touched[0] && touched[1]) pinchDist = touches[0].dst(touches[1]);
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer){
                if(pointer > 1 || !touched[pointer]) return;
                float dx = x - touches[pointer].x, dy = y - touches[pointer].y;
                touches[pointer].set(x, y);

                if(touched[0] && touched[1]){
                    float d = touches[0].dst(touches[1]);
                    if(pinchDist > 0f && d > 0f && width > 0f){
                        zoomAt((touches[0].x + touches[1].x) / 2f, (touches[0].y + touches[1].y) / 2f, d / pinchDist);
                    }
                    pinchDist = d;
                }else{
                    x0 -= dx / width / zoom;
                    y0 -= dy / height / zoom;
                    clampView();
                }
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, KeyCode button){
                if(pointer > 1) return;
                touched[pointer] = false;
                if(pointer == 0 && !touched[1] && Mathf.dst(x, y, downX, downY) < 8f){
                    addPoint(x, y);
                }
                if(!touched[0] || !touched[1]) pinchDist = 0f;
            }

        });
    }

    public void zoomIn(){
        zoomAt(width / 2f, height / 2f, 1.4f);
    }

    public void zoomOut(){
        zoomAt(width / 2f, height / 2f, 1f / 1.4f);
    }

    private void zoomAt(float localX, float localY, float factor){
        if(width <= 0f || height <= 0f) return;

        float vw = 1f / zoom, vh = 1f / zoom;
        float fx = Mathf.clamp(localX / width, 0f, 1f), fy = Mathf.clamp(localY / height, 0f, 1f);
        float wx = x0 + fx * vw, wy = y0 + fy * vh;

        zoom = Mathf.clamp(zoom * factor, 1f, maxZoom);
        vw = 1f / zoom;
        vh = 1f / zoom;

        x0 = wx - fx * vw;
        y0 = wy - fy * vh;
        clampView();
    }

    private void clampView(){
        x0 = Mathf.clamp(x0, 0f, 1f - 1f / zoom);
        y0 = Mathf.clamp(y0, 0f, 1f - 1f / zoom);
    }

    public void addPoint(float localX, float localY){
        if(world == null || host.route().size >= maxPoints || width <= 0f || height <= 0f) return;

        float vw = 1f / zoom, vh = 1f / zoom;
        float nx = Mathf.clamp(x0 + localX / width * vw, 0f, 1f);
        float ny = Mathf.clamp(y0 + localY / height * vh, 0f, 1f);

        host.route().add(new Vec2(nx * world.unitWidth(), ny * world.unitHeight()));
        push();
    }

    public void undo(){
        if(host.route().size > 0) host.route().remove(host.route().size - 1);
        push();
    }

    public void clear(){
        host.route().clear();
        push();
    }

    public void confirm(){
        if(host.route().isEmpty() || !host.canConfirm()) return;
        push();
        host.confirmRoute();
    }

    private void push(){
        Vec2[] points = new Vec2[host.route().size];
        for(int i = 0; i < points.length; i++){
            points[i] = new Vec2(host.route().get(i));
        }
        host.routeChanged(points);
    }

    @Override
    public void draw(){
        Draw.color(Color.black);
        Fill.crect(x, y, width, height);
        Draw.color();

        if(!headless && !clipBegin()) return;

        if(!headless){
            Texture texture = renderer.minimap.getTexture();
            if(texture != null){
                float vw = 1f / zoom, vh = 1f / zoom;
                view.set(texture);
                view.u = x0;
                view.u2 = x0 + vw;
                view.v = 1f - (y0 + vh);
                view.v2 = 1f - y0;
                Draw.rect(view, x + width / 2f, y + height / 2f, width, height);
            }
        }

        if(world != null){
            float vw = 1f / zoom, vh = 1f / zoom;
            float hx = host.hostX(), hy = host.hostY();
            Seq<Vec2> points = host.previewRoute();

            //the pair reads as one chain: station, waypoint, waypoint, station
            float px = mapX(hx, vw), py = mapY(hy, vh);
            Lines.stroke(2f, Pal.accent);
            for(Vec2 v : points){
                float mx = mapX(v.x, vw), my = mapY(v.y, vh);
                Lines.line(px, py, mx, my);
                px = mx;
                py = my;
            }

            //destination: a straight dashed link is enough when no waypoints are set
            float dx = host.destX(), dy = host.destY();
            boolean hasDest = !Float.isNaN(dx) && !Float.isNaN(dy);
            if(hasDest){
                float ex = mapX(dx, vw), ey = mapY(dy, vh);
                if(points.isEmpty()){
                    Drawf.dashLine(Pal.accent, px, py, ex, ey);
                }else{
                    Lines.line(px, py, ex, ey);
                }
            }

            //markers are drawn on top of the path so they stay readable
            Lines.stroke(2f, Pal.place);
            Lines.square(mapX(hx, vw), mapY(hy, vh), 6f, 45f);

            for(int i = 0; i < points.size; i++){
                float mx = mapX(points.get(i).x, vw), my = mapY(points.get(i).y, vh);
                Lines.stroke(2f, i == points.size - 1 ? Pal.remove : Pal.accent);
                Lines.circle(mx, my, 4f);
            }

            if(hasDest){
                float ex = mapX(dx, vw), ey = mapY(dy, vh);
                Lines.stroke(2f, Pal.accent);
                Lines.square(ex, ey, 7f, 45f);
                Lines.stroke(1.3f, Pal.accent);
                Lines.circle(ex, ey, 12f);
                Fill.circle(ex, ey, 2.4f);
            }

            //live drone marker, so the map shows where the cargo actually is
            float ux = host.droneX(), uy = host.droneY();
            if(!Float.isNaN(ux) && !Float.isNaN(uy)){
                float mx = mapX(ux, vw), my = mapY(uy, vh);
                Lines.stroke(1.6f, Color.white);
                Lines.circle(mx, my, 5.5f);
                Fill.circle(mx, my, 2.2f);
            }
        }

        Draw.reset();
        if(!headless) clipEnd();
    }

    private float mapX(float wx, float viewW){
        return x + ((wx / world.unitWidth() - x0) / viewW) * width;
    }

    private float mapY(float wy, float viewH){
        return y + ((wy / world.unitHeight() - y0) / viewH) * height;
    }
}
