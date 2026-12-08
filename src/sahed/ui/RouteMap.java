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
import mindustry.graphics.Pal;
import sahed.blocks.SahedLauncher.SahedLauncherBuild;

import static mindustry.Vars.*;

/**
 * Full-sector minimap used inside the launcher configuration.
 * Tap adds a route point; drag pans, mouse wheel or pinch zooms.
 */
public class RouteMap extends Element{
    public static final int maxPoints = 8;
    private static final float maxZoom = 8f;

    private final SahedLauncherBuild build;
    private final TextureRegion view = new TextureRegion();
    private final Vec2[] touches = {new Vec2(), new Vec2()};
    private final boolean[] touched = new boolean[2];

    /** View state: top-left corner in normalized world coordinates (0..1, y up). */
    private float zoom = 1f, x0 = 0f, y0 = 0f;
    private float pinchDist, downX, downY;

    public RouteMap(SahedLauncherBuild build){
        this.build = build;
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

            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY){
                zoomAt(x, y, amountY < 0f ? 1.2f : 1f / 1.2f);
                return true;
            }
        });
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
        if(world == null || build.route.size >= maxPoints || width <= 0f || height <= 0f) return;

        float vw = 1f / zoom, vh = 1f / zoom;
        float nx = Mathf.clamp(x0 + localX / width * vw, 0f, 1f);
        float ny = Mathf.clamp(y0 + localY / height * vh, 0f, 1f);

        build.route.add(new Vec2(nx * world.unitWidth(), ny * world.unitHeight()));
        push();
    }

    public void undo(){
        if(build.route.size > 0) build.route.remove(build.route.size - 1);
        push();
    }

    public void clear(){
        build.route.clear();
        push();
    }

    public void confirm(){
        if(build.route.isEmpty()) return;
        push();
        build.configure("confirm");
        build.confirmed = true;
    }

    private void push(){
        Vec2[] points = new Vec2[build.route.size];
        for(int i = 0; i < points.length; i++){
            points[i] = new Vec2(build.route.get(i));
        }
        build.configure(points);
        build.confirmed = false;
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
            float w = world.unitWidth(), h = world.unitHeight();
            float vw = 1f / zoom, vh = 1f / zoom;

            //launcher position
            Lines.stroke(2f, Pal.place);
            Lines.square(
                x + ((build.x / w - x0) / vw) * width,
                y + ((build.y / h - y0) / vh) * height,
                6f, 45f
            );

            float px = 0f, py = 0f;
            for(int i = 0; i < build.route.size; i++){
                Vec2 v = build.route.get(i);
                float sx = x + ((v.x / w - x0) / vw) * width;
                float sy = y + ((v.y / h - y0) / vh) * height;

                Lines.stroke(2f, i == build.route.size - 1 ? Pal.remove : Pal.accent);
                if(i > 0) Lines.line(px, py, sx, sy);
                Lines.circle(sx, sy, 4f);

                px = sx;
                py = sy;
            }
        }

        Draw.reset();
        if(!headless) clipEnd();
    }
}
