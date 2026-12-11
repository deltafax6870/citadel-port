package portchecks.citadel;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.world.entity.Entity;
import java.util.*;

/** Uses actual native poses and production part geometry; no game classes are replaced. */
public final class PartCaptureChecks {
    private static int assertions;
    private record Vertex(float x,float y,float z,int color,float u,float v,int overlay,int light,float nx,float ny,float nz) {}
    private record Command(BasicModelPart part,PoseStack.Pose pose,int light,int overlay,int color) {}
    private static class Sink implements VertexConsumer {
        final List<Vertex> vertices=new ArrayList<>();
        @Override public void addVertex(float x,float y,float z,int color,float u,float v,int overlay,int light,float nx,float ny,float nz) {
            vertices.add(new Vertex(x,y,z,color,u,v,overlay,light,nx,ny,nz));
        }
        private UnsupportedOperationException partial(){return new UnsupportedOperationException("Part must emit complete native vertices");}
        public VertexConsumer addVertex(float x,float y,float z){throw partial();}
        public VertexConsumer setColor(int r,int g,int b,int a){throw partial();}
        public VertexConsumer setColor(int color){throw partial();}
        public VertexConsumer setUv(float u,float v){throw partial();}
        public VertexConsumer setUv1(int u,int v){throw partial();}
        public VertexConsumer setUv2(int u,int v){throw partial();}
        public VertexConsumer setNormal(float x,float y,float z){throw partial();}
        public VertexConsumer setLineWidth(float width){throw partial();}
    }
    private static final class Capture extends Sink implements PartRenderCapture {
        final List<Command> commands=new ArrayList<>();
        @Override public void capturePart(BasicModelPart part,PoseStack.Pose pose,int light,int overlay,int color){commands.add(new Command(part,pose.copy(),light,overlay,color));}
    }
    private static void check(boolean condition,String message){assertions++;if(!condition)throw new AssertionError(message);}
    private static void verify(BasicModelPart root,BasicModelPart child,Runnable mutate) {
        var pose=new PoseStack();pose.translate(1.25,-3.5,2.75);pose.scale(0.7F,1.2F,0.9F);
        var immediate=new Sink();root.render(pose,immediate,0x00E000B0,0x000A0000,0xA1B2C3D4);
        var captured=new Capture();root.render(pose,captured,0x00E000B0,0x000A0000,0xA1B2C3D4);
        check(captured.vertices.isEmpty(),"Extraction emitted vertices rather than part commands");
        check(captured.commands.size()==2,"Visible parent/child geometry was not captured independently");
        check(immediate.vertices.size()==48,"Unexpected native cube geometry");
        mutate.run();
        var replay=new Sink();
        for(var command:captured.commands)command.part.renderGeometry(command.pose,replay,command.light,command.overlay,command.color);
        check(immediate.vertices.equals(replay.vertices),"Deferred geometry changed after model transforms/visibility were mutated");
        for(var vertex:replay.vertices){check(vertex.light==0x00E000B0 && vertex.overlay==0x000A0000 && vertex.color==0xA1B2C3D4,"Captured attributes changed");}
        var hidden=new Capture();root.render(new PoseStack(),hidden,0,0,-1);check(hidden.commands.isEmpty(),"Hidden geometry was captured");
    }
    public static void main(String[] args) {
        var basicModel=new BasicEntityModel<Entity>() {
            public Iterable<BasicModelPart> parts(){return List.of();}
            public void setupAnim(Entity entity,float a,float b,float c,float d,float e){}
        };
        var parent=new BasicModelPart(basicModel);parent.addBox(-2,-3,-1,4,6,2);parent.rotateAngleX=0.35F;parent.rotationPointY=4;
        var child=new BasicModelPart(basicModel);child.addBox(-1,-1,-1,2,2,2);child.rotationPointX=3;child.rotateAngleZ=-0.6F;parent.addChild(child);
        verify(parent,child,()->{parent.rotateAngleX=2.5F;parent.rotationPointY=100;parent.showModel=false;child.rotateAngleZ=1.5F;child.showModel=false;});
        var advancedModel=new AdvancedEntityModel<Entity>() {
            public Iterable<BasicModelPart> parts(){return List.of();}
            public Iterable<AdvancedModelBox> getAllParts(){return List.of();}
            public void setupAnim(Entity entity,float a,float b,float c,float d,float e){}
        };
        var advanced=new AdvancedModelBox(advancedModel);advanced.addBox(-2,-3,-1,4,6,2,0,false);advanced.setScale(1.7F,0.6F,1.2F);advanced.setShouldScaleChildren(false);advanced.rotateAngleY=0.8F;
        var advancedChild=new AdvancedModelBox(advancedModel);advancedChild.addBox(-1,-1,-1,2,2,2,0,false);advancedChild.rotationPointY=-4;advancedChild.rotateAngleX=-0.3F;advanced.addChild(advancedChild);
        verify(advanced,advancedChild,()->{advanced.setScale(0,0,0);advanced.rotateAngleY=-2;advanced.showModel=false;advancedChild.showModel=false;});
        System.out.println("Native deferred part capture passed "+assertions+" assertions, including frozen transforms, normals, visibility, attributes and scaleChildren behavior");
    }
}
