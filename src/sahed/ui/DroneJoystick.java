package sahed.ui;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.input.KeyCode;
import arc.math.Mathf;
import arc.scene.Element;
import arc.scene.event.InputEvent;
import arc.scene.event.InputListener;
import arc.scene.event.Touchable;
import mindustry.graphics.Pal;

/**
 * Round analog stick for the on-screen control of a manually piloted drone.
 * The knob offset is exposed as -1..1 on both axes.
 */
public class DroneJoystick extends Element{
    private static final float deadZone = 0.12f;

    private boolean touched;
    private float axisX, axisY;

    public DroneJoystick(){
        touchable = Touchable.enabled;

        addListener(new InputListener(){
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, KeyCode button){
                touched = true;
                updateAxis(x, y);
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer){
                if(touched) updateAxis(x, y);
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, KeyCode button){
                release();
            }
        });

        update(() -> {
            //a lost "finger up" must never leave the drone flying on its own
            if(touched && !Core.input.isTouched()) release();
        });
    }

    public float axisX(){
        return axisX;
    }

    public float axisY(){
        return axisY;
    }

    public boolean touched(){
        return touched;
    }

    public void release(){
        touched = false;
        axisX = axisY = 0f;
    }

    private void updateAxis(float x, float y){
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.max(1f, Math.min(cx, cy));
        float dx = (x - cx) / r, dy = (y - cy) / r;
        float len = Mathf.len(dx, dy);

        if(len > 1f){
            dx /= len;
            dy /= len;
            len = 1f;
        }
        if(len < deadZone){
            dx = dy = 0f;
        }

        axisX = dx;
        axisY = dy;
    }

    @Override
    public void draw(){
        float cx = x + getWidth() / 2f, cy = y + getHeight() / 2f;
        float r = Math.min(getWidth(), getHeight()) / 2f;

        Draw.color(0f, 0f, 0f, touched ? 0.5f : 0.36f);
        Fill.circle(cx, cy, r);

        Lines.stroke(3f);
        Draw.color(Pal.accent, touched ? 0.95f : 0.6f);
        Lines.circle(cx, cy, Math.max(r - 2f, 0f));

        Lines.stroke(2f);
        Draw.color(Pal.accent, 0.22f);
        Lines.circle(cx, cy, r * 0.5f);

        Draw.color(Pal.accent, 0.4f);
        for(int i = 0; i < 4; i++){
            float angle = i * 90f;
            Lines.lineAngle(
                cx + Mathf.cosDeg(angle) * r * 0.7f,
                cy + Mathf.sinDeg(angle) * r * 0.7f,
                angle,
                r * 0.16f
            );
        }

        float kx = cx + axisX * r * 0.62f, ky = cy + axisY * r * 0.62f;
        Draw.color(0f, 0f, 0f, 0.35f);
        Fill.circle(kx + 2f, ky - 2f, r * 0.3f);
        Draw.color(Pal.accent, touched ? 1f : 0.85f);
        Fill.circle(kx, ky, r * 0.3f);
        Draw.color(1f, 1f, 1f, 0.35f);
        Fill.circle(kx - r * 0.07f, ky + r * 0.07f, r * 0.12f);

        Draw.reset();
    }
}
