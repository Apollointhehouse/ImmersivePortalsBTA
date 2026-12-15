package qouteall.q_misc_util.my_util;

import net.minecraft.core.TilePos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.util.phys.AABB;
import org.joml.Vector3d;
import org.apache.commons.lang3.Validate;
import org.jetbrains.annotations.Nullable;
import qouteall.q_misc_util.Helper;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class IntBox {

    public final TilePos l;
    public final TilePos h;

    public IntBox(TilePos l, TilePos h) {
        this.l = Helper.min(l, h);
        this.h = Helper.max(l, h);
    }

    public static IntBox fromBasePointAndSize(
        TilePos basePoint, TilePos areaSize
    ) {
        return new IntBox(
            basePoint,
            basePoint.offset(areaSize).offset(-1, -1, -1)
        );
    }

    // Note the offset is one-block shorter than size
    public static IntBox fromPosAndOffset(
        TilePos pos, TilePos offset
    ) {
        return new IntBox(pos, pos.offset(offset));
    }

    public IntBox expandOrShrink(Vec3i offset) {
        return new IntBox(
            l.subtract(offset),
            h.offset(offset)
        );
    }

    public IntBox getExpanded(Direction.Axis axis, int n) {
        return expandOrShrink(
            Helper.scale(
                Direction.get(
                    Direction.AxisDirection.POSITIVE, axis
                ).getNormal(),
                n
            )
        );
    }

    public IntBox getExpanded(Direction direction, int n) {
        if (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            return new IntBox(
                l,
                h.offset(Helper.scale(direction.getNormal(), n))
            );
        }
        else {
            return new IntBox(
                l.offset(Helper.scale(direction.getNormal(), n)),
                h
            );
        }
    }

    public Stream<TilePos> stream() {
        return IntStream.range(l.getX(), h.getX() + 1).boxed().flatMap(
            x -> IntStream.range(l.getY(), h.getY() + 1).boxed().flatMap(
                y -> IntStream.range(l.getZ(), h.getZ() + 1).boxed().map(
                    z -> new TilePos(x, y, z)
                )
            )
        );
    }

    //it will get only one mutable block pos object
    //don't store its reference. store its copy
    public Stream<TilePos> fastStream() {
        return TilePos.betweenClosedStream(l, h);
    }

    public TilePos getSize() {
        return h.offset(1, 1, 1).subtract(l);
    }

    public TilePos getDiagonalOffset() {
        return h.subtract(l);
    }

    public IntBox getSurfaceLayer(
        Direction.Axis axis,
        Direction.AxisDirection axisDirection
    ) {
        if (axisDirection == Direction.AxisDirection.NEGATIVE) {
            IntBox result = new IntBox(
                l,
                new TilePos(
                    (axis == Direction.Axis.X ? l : h).getX(),
                    (axis == Direction.Axis.Y ? l : h).getY(),
                    (axis == Direction.Axis.Z ? l : h).getZ()
                )
            );

            return result;
        }
        else {
            IntBox result = new IntBox(
                new TilePos(
                    (axis == Direction.Axis.X ? h : l).getX(),
                    (axis == Direction.Axis.Y ? h : l).getY(),
                    (axis == Direction.Axis.Z ? h : l).getZ()
                ),
                h
            );

            return result;
        }
    }

    public IntBox getSurfaceLayer(
        Direction facing
    ) {
        return getSurfaceLayer(
            facing.getAxis(),
            facing.getAxisDirection()
        );
    }

    @Nullable
    public static IntBox getIntersect(
        IntBox a,
        IntBox b
    ) {
        TilePos l = Helper.max(a.l, b.l);
        TilePos h = Helper.min(a.h, b.h);

        if (l.getX() > h.getX()) {
            return null;
        }
        if (l.getY() > h.getY()) {
            return null;
        }
        if (l.getZ() > h.getZ()) {
            return null;
        }

        return new IntBox(l, h);
    }

    public IntBox map(
        Function<TilePos, TilePos> func1,
        Function<TilePos, TilePos> func2
    ) {
        return new IntBox(
            func1.apply(l),
            func2.apply(h)
        );
    }

    public TilePos getCenter() {
        return Helper.divide(l.offset(h), 2);
    }

    public Vector3d getCenterVec() {
        return new Vector3d(
            (l.getX() + h.getX() + 1) / 2.0,
            (l.getY() + h.getY() + 1) / 2.0,
            (l.getZ() + h.getZ() + 1) / 2.0
        );
    }

    public IntBox getAdjusted(
        int dxa, int dya, int dza,
        int dxb, int dyb, int dzb
    ) {
        return new IntBox(
            l.offset(dxa, dya, dza),
            h.offset(dxb, dyb, dzb)
        );
    }

    public Stream<TilePos> forSixSurfaces(
        Function<Stream<IntBox>, Stream<IntBox>> mapper
    ) {
        IntBox[] array = {
            getSurfaceLayer(Direction.DOWN),
            getSurfaceLayer(Direction.NORTH).getAdjusted(
                0, 1, 0,
                0, 0, 0
            ),
            getSurfaceLayer(Direction.SOUTH).getAdjusted(
                0, 1, 0,
                0, 0, 0
            ),
            getSurfaceLayer(Direction.WEST).getAdjusted(
                0, 1, 1,
                0, 0, -1
            ),
            getSurfaceLayer(Direction.EAST).getAdjusted(
                0, 1, 1,
                0, 0, -1
            ),
            getSurfaceLayer(Direction.UP).getAdjusted(
                1, 0, 1,
                -1, 0, -1
            )
        };

        return mapper.apply(
            Arrays.stream(array).filter(intBox -> true)
        ).flatMap(
            IntBox::stream
        );
    }

    public IntBox getMoved(Vec3i offset) {
        return new IntBox(
            l.offset(offset),
            h.offset(offset)
        );
    }

    public static IntBox getContainingBox(
        IntBox box1,
        IntBox box2
    ) {
        return new IntBox(
            Helper.min(
                box1.l,
                box2.l
            ),
            Helper.max(
                box1.h,
                box2.h
            )
        );
    }

    public IntBox getSubBoxInCenter(TilePos subBoxSize) {
        TilePos thisSize = getSize();
        Validate.isTrue(thisSize.getX() >= subBoxSize.getX());
        Validate.isTrue(thisSize.getY() >= subBoxSize.getY());
        Validate.isTrue(thisSize.getZ() >= subBoxSize.getZ());
        return fromBasePointAndSize(Helper.divide(thisSize.subtract(subBoxSize), 2).offset(l), subBoxSize);
    }

    public TilePos[] getEightVertices() {
        return new TilePos[]{
            new TilePos(l.getX(), l.getY(), l.getZ()),
            new TilePos(l.getX(), l.getY(), h.getZ()),
            new TilePos(l.getX(), h.getY(), l.getZ()),
            new TilePos(l.getX(), h.getY(), h.getZ()),
            new TilePos(h.getX(), l.getY(), l.getZ()),
            new TilePos(h.getX(), l.getY(), h.getZ()),
            new TilePos(h.getX(), h.getY(), l.getZ()),
            new TilePos(h.getX(), h.getY(), h.getZ())
        };
    }

    public AABB toRealNumberBox() {
        return new AABB(
            l.getX(),
            l.getY(),
            l.getZ(),
            h.getX() + 1,
            h.getY() + 1,
            h.getZ() + 1
        );
    }

    public static IntBox fromRealNumberBox(AABB aabb) {
        int minX = (int) Math.floor(aabb.minX + 0.00001); // add 0.00001 to avoid -1.00000001 become -2
        int minY = (int) Math.floor(aabb.minY + 0.00001);
        int minZ = (int) Math.floor(aabb.minZ + 0.00001);
        int maxX = (int) Math.ceil(aabb.maxX - 0.00001);
        int maxY = (int) Math.ceil(aabb.maxY - 0.00001);
        int maxZ = (int) Math.ceil(aabb.maxZ - 0.00001);
        return new IntBox(
            new TilePos(minX, minY, minZ), new TilePos(maxX - 1, maxY - 1, maxZ - 1)
        );
    }

    public IntBox getExpanded(TilePos newPoint) {
        return new IntBox(
            Helper.min(l, newPoint), Helper.max(h, newPoint)
        );
    }

    public boolean contains(TilePos pos) {
        return pos.getX() >= l.getX() &&
            pos.getX() <= h.getX() &&
            pos.getY() >= l.getY() &&
            pos.getY() <= h.getY() &&
            pos.getZ() >= l.getZ() &&
            pos.getZ() <= h.getZ();
    }

    public boolean contains(IntBox box) {
        return contains(box.l) && contains(box.h);
    }

    public TilePos selectCoordinateFromBox(boolean high) {
        return high ? h : l;
    }

    public IntBox[] get12Edges() {
        return new IntBox[]{
            new IntBox(
                selectCoordinateFromBox(false, false, false),
                selectCoordinateFromBox(false, false, true)
            ),
            new IntBox(
                selectCoordinateFromBox(false, true, false),
                selectCoordinateFromBox(false, true, true)
            ),
            new IntBox(
                selectCoordinateFromBox(true, false, false),
                selectCoordinateFromBox(true, false, true)
            ),
            new IntBox(
                selectCoordinateFromBox(true, true, false),
                selectCoordinateFromBox(true, true, true)
            ),

            new IntBox(
                selectCoordinateFromBox(false, false, false),
                selectCoordinateFromBox(false, true, false)
            ),
            new IntBox(
                selectCoordinateFromBox(false, false, true),
                selectCoordinateFromBox(false, true, true)
            ),
            new IntBox(
                selectCoordinateFromBox(true, false, false),
                selectCoordinateFromBox(true, true, false)
            ),
            new IntBox(
                selectCoordinateFromBox(true, false, true),
                selectCoordinateFromBox(true, true, true)
            ),

            new IntBox(
                selectCoordinateFromBox(false, false, false),
                selectCoordinateFromBox(true, false, false)
            ),
            new IntBox(
                selectCoordinateFromBox(false, false, true),
                selectCoordinateFromBox(true, false, true)
            ),
            new IntBox(
                selectCoordinateFromBox(false, true, false),
                selectCoordinateFromBox(true, true, false)
            ),
            new IntBox(
                selectCoordinateFromBox(false, true, true),
                selectCoordinateFromBox(true, true, true)
            )
        };
    }

    public TilePos selectCoordinateFromBox(boolean xUp, boolean yUp, boolean zUp) {
        return new TilePos(
            selectCoordinateFromBox(xUp).getX(),
            selectCoordinateFromBox(yUp).getY(),
            selectCoordinateFromBox(zUp).getZ()
        );
    }

    public static IntBox getBoxByPosAndSignedSize(
        TilePos basePos,
        TilePos signedSize
    ) {
        return new IntBox(
            basePos,
            new TilePos(
                getEndCoordWithSignedSize(basePos.getX(), signedSize.getX()),
                getEndCoordWithSignedSize(basePos.getY(), signedSize.getY()),
                getEndCoordWithSignedSize(basePos.getZ(), signedSize.getZ())
            )
        );
    }

    private static int getEndCoordWithSignedSize(int base, int signedSize) {
        if (signedSize > 0) {
            return base + signedSize - 1;
        }
        else if (signedSize < 0) {
            return base + signedSize + 1;
        }
        else {
            throw new IllegalArgumentException("Signed size cannot be zero");
        }
    }

    public boolean isOnSurface(TilePos pos) {
        boolean xOnEnd = pos.getX() == l.getX() || pos.getX() == h.getX();
        boolean yOnEnd = pos.getY() == l.getY() || pos.getY() == h.getY();
        boolean zOnEnd = pos.getZ() == l.getZ() || pos.getZ() == h.getZ();

        return xOnEnd || yOnEnd || zOnEnd;
    }

    public boolean isOnEdge(TilePos pos) {
        boolean xOnEnd = pos.getX() == l.getX() || pos.getX() == h.getX();
        boolean yOnEnd = pos.getY() == l.getY() || pos.getY() == h.getY();
        boolean zOnEnd = pos.getZ() == l.getZ() || pos.getZ() == h.getZ();

        return (xOnEnd && yOnEnd) || (yOnEnd && zOnEnd) || (zOnEnd && xOnEnd);
    }

    public boolean isOnVertex(TilePos pos) {
        boolean xOnEnd = pos.getX() == l.getX() || pos.getX() == h.getX();
        boolean yOnEnd = pos.getY() == l.getY() || pos.getY() == h.getY();
        boolean zOnEnd = pos.getZ() == l.getZ() || pos.getZ() == h.getZ();

        return xOnEnd && yOnEnd && zOnEnd;
    }

    /**
     * Move the inner box to be inside this box
     */
    public IntBox confineInnerBox(IntBox innerBox) {
        int offsetX = getOffsetForConfiningIntegerRange(
            l.getX(), h.getX(),
            innerBox.l.getX(), innerBox.h.getX()
        );
        int offsetY = getOffsetForConfiningIntegerRange(
            l.getY(), h.getY(),
            innerBox.l.getY(), innerBox.h.getY()
        );
        int offsetZ = getOffsetForConfiningIntegerRange(
            l.getZ(), h.getZ(),
            innerBox.l.getZ(), innerBox.h.getZ()
        );

        return innerBox.getMoved(new TilePos(offsetX, offsetY, offsetZ));
    }

    public static int getOffsetForConfiningIntegerRange(
        int outerRangeStart,
        int outerRangeEnd, // inclusive
        int innerRangeStart,
        int innerRangeEnd // inclusive
    ) {
        int outerRangeSize = outerRangeEnd - outerRangeStart + 1;
        int innerRangeSize = innerRangeEnd - innerRangeStart + 1;

        Validate.isTrue(
            outerRangeSize >= innerRangeSize,
            "cannot confine range (%d %d) to (%d %d)",
            innerRangeStart, innerRangeEnd, outerRangeStart, outerRangeEnd
        );

        // if it's already inside, no need to move
        if (innerRangeStart >= outerRangeStart && innerRangeEnd <= outerRangeEnd) {
            return 0;
        }

        if (innerRangeStart < outerRangeStart) {
            // move to right
            return outerRangeStart - innerRangeStart;
        }
        else {
            // move to left
            return outerRangeEnd - innerRangeEnd;
        }
    }

    public TilePos getVertex(boolean xPosi, boolean yPosi, boolean zPosi) {
        return new TilePos(
            xPosi ? h.getX() : l.getX(),
            yPosi ? h.getY() : l.getY(),
            zPosi ? h.getZ() : l.getZ()
        );
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();

        tag.putInt("lX", l.getX());
        tag.putInt("lY", l.getY());
        tag.putInt("lZ", l.getZ());

        tag.putInt("hX", h.getX());
        tag.putInt("hY", h.getY());
        tag.putInt("hZ", h.getZ());

        return tag;
    }

    public static IntBox fromTag(CompoundTag tag) {
        return new IntBox(
            new TilePos(
                tag.getInt("lX"),
                tag.getInt("lY"),
                tag.getInt("lZ")
            ),
            new TilePos(
                tag.getInt("hX"),
                tag.getInt("hY"),
                tag.getInt("hZ")
            )
        );
    }

    @Override
    public String toString() {
        return String.format(
            "(%d %d %d)-(%d %d %d)",
            l.getX(), l.getY(), l.getZ(),
            h.getX(), h.getY(), h.getZ()
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        IntBox intBox = (IntBox) o;
        return l.equals(intBox.l) &&
            h.equals(intBox.h);
    }

    @Override
    public int hashCode() {
        return Objects.hash(l, h);
    }
}
