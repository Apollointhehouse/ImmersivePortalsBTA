package qouteall.imm_ptl.core.portal.nether_portal;

import net.minecraft.core.TilePos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import com.mojang.nbt.tags.CompoundTag;
import com.mojang.nbt.tags.IntTag;
import com.mojang.nbt.tags.ListTag;
import net.minecraft.util.Tuple;
import org.joml.Vector3d;
import org.apache.commons.lang3.Validate;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.shape.SpecialFlatPortalShape;
import qouteall.q_misc_util.Helper;
import qouteall.q_misc_util.my_util.IntBox;
import qouteall.q_misc_util.my_util.Mesh2D;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// TODO eventually replace it with FastBlockPortalShape
public class BlockPortalShape {
    public static int defaultLengthLimit = 64;
    public TilePos anchor;
    public Set<TilePos> area;
    public IntBox innerAreaBox;
    public IntBox totalAreaBox;
    public Direction.Axis axis;
    public Set<TilePos> frameAreaWithoutCorner;
    public Set<TilePos> frameAreaWithCorner;

    public TilePos firstFramePos;

    public BlockPortalShape(
        Set<TilePos> area, Direction.Axis axis
    ) {
        this.area = area;
        this.axis = axis;

        calcAnchor();

        calcFrameArea();

        calcAreaBox();
    }

    public BlockPortalShape(
        CompoundTag tag
    ) {
        this(
            readArea(tag.getList("poses", 3)),
            Direction.Axis.values()[tag.getInt("axis")]
        );
    }

    private static Set<TilePos> readArea(ListTag list) {
        int size = list.size();

        Validate.isTrue(size % 3 == 0);
        Set<TilePos> result = new HashSet<>();

        for (int i = 0; i < size / 3; i++) {
            result.add(new TilePos(
                list.getInt(i * 3 + 0),
                list.getInt(i * 3 + 1),
                list.getInt(i * 3 + 2)
            ));
        }

        return result;
    }

    public static BlockPortalShape fromTag(CompoundTag tag) {
        return new BlockPortalShape(tag);
    }

    public CompoundTag toTag() {
        CompoundTag data = new CompoundTag();
        ListTag list = new ListTag();

        area.forEach(TilePos -> {
            list.add(list.size(), IntTag.valueOf(TilePos.getX()));
            list.add(list.size(), IntTag.valueOf(TilePos.getY()));
            list.add(list.size(), IntTag.valueOf(TilePos.getZ()));
        });

        data.put("poses", list);
        data.putInt("axis", axis.ordinal());

        return data;
    }

    public void calcAnchor() {
        anchor = area.stream()
            .min(
                Comparator.<TilePos>comparingInt(
                    Vec3i::getX
                ).<TilePos>thenComparingInt(
                    Vec3i::getY
                ).<TilePos>thenComparingInt(
                    Vec3i::getZ
                )
            ).get();

        Validate.notNull(anchor);
    }

    public void calcAreaBox() {
        innerAreaBox = Helper.reduce(
            new IntBox(anchor, anchor),
            area.stream(),
            IntBox::getExpanded
        );
        totalAreaBox = Helper.reduce(
            new IntBox(anchor, anchor),
            frameAreaWithoutCorner.stream(),
            IntBox::getExpanded
        );
    }

    public void calcFrameArea() {
        Direction[] directions = Helper.getAnotherFourDirections(axis);
        frameAreaWithoutCorner = area.stream().flatMap(
            TilePos -> Stream.of(
                TilePos.offset(directions[0].getNormal()),
                TilePos.offset(directions[1].getNormal()),
                TilePos.offset(directions[2].getNormal()),
                TilePos.offset(directions[3].getNormal())
            )
        ).filter(
            TilePos -> !area.contains(TilePos)
        ).collect(Collectors.toSet());

        TilePos[] cornerOffsets = {
            new TilePos(directions[0].getNormal()).offset(directions[1].getNormal()),
            new TilePos(directions[1].getNormal()).offset(directions[2].getNormal()),
            new TilePos(directions[2].getNormal()).offset(directions[3].getNormal()),
            new TilePos(directions[3].getNormal()).offset(directions[0].getNormal())
        };

        frameAreaWithCorner = area.stream().flatMap(
            TilePos -> Stream.of(
                TilePos.offset(cornerOffsets[0]),
                TilePos.offset(cornerOffsets[1]),
                TilePos.offset(cornerOffsets[2]),
                TilePos.offset(cornerOffsets[3])
            )
        ).filter(
            TilePos -> !area.contains(TilePos)
        ).collect(Collectors.toSet());
        frameAreaWithCorner.addAll(frameAreaWithoutCorner);

        firstFramePos = frameAreaWithoutCorner.iterator().next();
    }

    @Nullable
    public static BlockPortalShape findArea(
        TilePos startingPos,
        Direction.Axis axis,
        Predicate<TilePos> isAir,
        Predicate<TilePos> isObsidian
    ) {
        return findArea(startingPos, axis, isAir, isObsidian, defaultLengthLimit);
    }

    @Nullable
    public static BlockPortalShape findArea(
        TilePos startingPos,
        Direction.Axis axis,
        Predicate<TilePos> isAir,
        Predicate<TilePos> isObsidian,
        int lengthLimit
    ) {
        if (!isAir.test(startingPos)) {
            return null;
        }

        return findShapeWithoutRegardingStartingPos(startingPos, axis, isAir, isObsidian, lengthLimit);
    }

    @Nullable
    public static BlockPortalShape findShapeWithoutRegardingStartingPos(
        TilePos startingPos, Direction.Axis axis, Predicate<TilePos> isAir, Predicate<TilePos> isObsidian
    ) {
        return findShapeWithoutRegardingStartingPos(startingPos, axis, isAir, isObsidian, defaultLengthLimit);
    }

    @Nullable
    private static BlockPortalShape findShapeWithoutRegardingStartingPos(
        TilePos startingPos, Direction.Axis axis,
        Predicate<TilePos> isAir, Predicate<TilePos> isObsidian,
        int lengthLimit
    ) {
        startingPos = startingPos.immutable();

        Set<TilePos> area = new HashSet<>();
        area.add(startingPos);

        Direction[] directions = Helper.getAnotherFourDirections(axis);
        boolean isNormalFrame = findAreaBreadthFirst(
            startingPos,
            isAir,
            isObsidian,
            directions,
            area,
            startingPos,
            lengthLimit
        );

        if (!isNormalFrame) {
            return null;
        }

        BlockPortalShape result = new BlockPortalShape(area, axis);

        TilePos innerSize = result.innerAreaBox.getSize();
        if (innerSize.getX() > lengthLimit || innerSize.getY() > lengthLimit || innerSize.getZ() > lengthLimit) {
            return null;
        }

        return result;
    }

    private static boolean findAreaBreadthFirst(
        TilePos startingPos,
        Predicate<TilePos> isAir,
        Predicate<TilePos> isObsidian,
        Direction[] directions,
        Set<TilePos> foundArea,
        TilePos initialPos,
        int lengthLimit
    ) {

        ArrayDeque<TilePos> newlyAdded = new ArrayDeque<>();
        newlyAdded.addLast(startingPos);

        while (!newlyAdded.isEmpty()) {
            if (foundArea.size() > (lengthLimit * lengthLimit)) {
                return false;
            }

            TilePos last = newlyAdded.pollFirst();
            for (Direction direction : directions) {
                TilePos curr = last.relative(direction).immutable();
                if (!foundArea.contains(curr)) {
                    if (isAir.test(curr)) {
                        newlyAdded.addLast(curr);
                        foundArea.add(curr);
                    }
                    else if (isObsidian.test(curr)) {
                        //nothing happens
                    }
                    else {
                        return false;
                    }
                }
            }

            TilePos delta = initialPos.subtract(startingPos);
            if (Math.abs(delta.getX()) > lengthLimit ||
                Math.abs(delta.getY()) > lengthLimit ||
                Math.abs(delta.getZ()) > lengthLimit
            ) {
                return false;
            }
        }

        return true;
    }

    //return null for not match
    @Nullable
    public BlockPortalShape matchShape(
        Predicate<TilePos> isAir,
        Predicate<TilePos> isObsidian,
        TilePos newAnchor,
        TilePos.MutableTilePos temp
    ) {
        if (!isAir.test(newAnchor)) {
            return null;
        }

        boolean testFrame = testFrameWithoutCorner(isObsidian, newAnchor, temp);

        if (!testFrame) {
            return null;
        }

        boolean testAir = area.stream().map(
            TilePos -> temp.set(
                TilePos.getX() - anchor.getX() + newAnchor.getX(),
                TilePos.getY() - anchor.getY() + newAnchor.getY(),
                TilePos.getZ() - anchor.getZ() + newAnchor.getZ()
            )
            //TilePos.subtract(anchor).add(newAnchor)
        ).allMatch(
            isAir
        );

        if (!testAir) {
            return null;
        }

        return getShapeWithMovedAnchor(newAnchor);
    }

    private boolean testFrameWithoutCorner(
        Predicate<TilePos> isObsidian,
        TilePos newAnchor,
        TilePos.MutableTilePos temp
    ) {
        Function<TilePos, TilePos.MutableTilePos> mapper = TilePos -> temp.set(
            TilePos.getX() - anchor.getX() + newAnchor.getX(),
            TilePos.getY() - anchor.getY() + newAnchor.getY(),
            TilePos.getZ() - anchor.getZ() + newAnchor.getZ()
        );

        //does this have optimization effect?
        if (!isObsidian.test(mapper.apply(firstFramePos))) {
            return false;
        }

        return frameAreaWithoutCorner.stream().map(mapper).allMatch(isObsidian);
    }

    public BlockPortalShape getShapeWithMovedAnchor(
        TilePos newAnchor
    ) {
        TilePos offset = newAnchor.subtract(anchor);
        return new BlockPortalShape(
            area.stream().map(
                TilePos -> TilePos.offset(offset)
            ).collect(Collectors.toSet()),
            axis
        );
    }

    public boolean isFrameIntact(
        Predicate<TilePos> isObsidian
    ) {
        return frameAreaWithoutCorner.stream().allMatch(isObsidian);
    }

    public boolean isPortalIntact(
        Predicate<TilePos> isPortalBlock,
        Predicate<TilePos> isObsidian
    ) {
        return isFrameIntact(isObsidian) &&
            area.stream().allMatch(isPortalBlock);
    }

    public void initPortalPosAxisShape(Portal portal, Direction.AxisDirection axisDirection) {
        Vector3d center = innerAreaBox.getCenterVec();
        portal.setPos(center.x, center.y, center.z);

        initPortalAxisShape(portal, center, Direction.fromAxisAndDirection(axis, axisDirection));
    }

    public void initPortalAxisShape(Portal portal, Vector3d center, Direction facing) {
        Validate.isTrue(facing.getAxis() == axis);

        Tuple<Direction, Direction> perpendicularDirections = Helper.getPerpendicularDirections(facing);
        Direction wDirection = perpendicularDirections.getA();
        Direction hDirection = perpendicularDirections.getB();

        portal.setAxisW(Vector3d.atLowerCornerOf(wDirection.getNormal()));
        portal.setAxisH(Vector3d.atLowerCornerOf(hDirection.getNormal()));
        portal.setWidth(Helper.getCoordinate(innerAreaBox.getSize(), wDirection.getAxis()));
        portal.setHeight(Helper.getCoordinate(innerAreaBox.getSize(), hDirection.getAxis()));

        Vector3d offset = Vector3d.atLowerCornerOf(
            Direction.get(Direction.AxisDirection.POSITIVE, axis)
                .getNormal()
        ).scale(0.5);

        if (isRectangle()) {
            portal.setPortalShapeToDefault();
        }
        else {
            Mesh2D mesh2D = new Mesh2D();
            double halfWidth = portal.getWidth() / 2;
            double halfHeight = portal.getHeight() / 2;

            Vector3d axisW = portal.getAxisW();
            Vector3d axisH = portal.getAxisH();

            area.forEach(part -> {
                Vector3d p1 = Vector3d.atLowerCornerOf(part).add(offset);
                Vector3d p2 = Vector3d.atLowerCornerOf(part).add(1, 1, 1).add(offset);
                double p1LocalX = p1.subtract(center).dot(axisW);
                double p1LocalY = p1.subtract(center).dot(axisH);
                double p2LocalX = p2.subtract(center).dot(axisW);
                double p2LocalY = p2.subtract(center).dot(axisH);
                mesh2D.addQuad(
                    p1LocalX / halfWidth, p1LocalY / halfHeight,
                    p2LocalX / halfWidth, p2LocalY / halfHeight
                );
            });

            mesh2D.simplify();

            portal.setPortalShape(new SpecialFlatPortalShape(mesh2D));
        }
    }

    public BlockPortalShape matchShapeWithMovedFirstFramePos(
        Predicate<TilePos> isAir,
        Predicate<TilePos> isObsidian,
        TilePos newFirstObsidianPos,
        TilePos.MutableTilePos temp
    ) {
        boolean testFrame = frameAreaWithoutCorner.stream().map(TilePos1 -> temp.set(
            TilePos1.getX() - firstFramePos.getX() + newFirstObsidianPos.getX(),
            TilePos1.getY() - firstFramePos.getY() + newFirstObsidianPos.getY(),
            TilePos1.getZ() - firstFramePos.getZ() + newFirstObsidianPos.getZ()
        )).allMatch(isObsidian);

        if (!testFrame) {
            return null;
        }

        boolean testAir = area.stream().map(TilePos -> temp.set(
            TilePos.getX() - firstFramePos.getX() + newFirstObsidianPos.getX(),
            TilePos.getY() - firstFramePos.getY() + newFirstObsidianPos.getY(),
            TilePos.getZ() - firstFramePos.getZ() + newFirstObsidianPos.getZ()
        )).allMatch(isAir);

        if (!testAir) {
            return null;
        }

        TilePos offset = newFirstObsidianPos.subtract(firstFramePos);
        return new BlockPortalShape(
            area.stream().map(
                TilePos -> TilePos.offset(offset)
            ).collect(Collectors.toSet()),
            axis
        );
    }

    public static boolean isSquareShape(BlockPortalShape shape, int length) {
        TilePos areaSize = shape.innerAreaBox.getSize();

        Tuple<Direction.Axis, Direction.Axis> xs = Helper.getAnotherTwoAxis(shape.axis);

        return Helper.getCoordinate(areaSize, xs.getA()) == length &&
            Helper.getCoordinate(areaSize, xs.getB()) == length &&
            shape.area.size() == (length * length);
    }

    public static BlockPortalShape getSquareShapeTemplate(
        Direction.Axis axis,
        int length
    ) {
        Tuple<Direction, Direction> perpendicularDirections = Helper.getPerpendicularDirections(
            Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE)
        );

        Set<TilePos> area = new HashSet<>();

        for (int i = 0; i < length; i++) {
            for (int j = 0; j < length; j++) {
                area.add(
                    TilePos.ZERO.relative(perpendicularDirections.getA(), i)
                        .relative(perpendicularDirections.getB(), j)
                );
            }
        }

        return new BlockPortalShape(area, axis);
    }

    public BlockPortalShape getShapeWithMovedTotalAreaBox(IntBox newTotalAreaBox) {
        Validate.isTrue(totalAreaBox.getSize().equals(newTotalAreaBox.getSize()));

        return getShapeWithMovedAnchor(
            newTotalAreaBox.l.subtract(totalAreaBox.l)
                .offset(anchor)
        );
    }

    public int getShapeInnerLength() {
        TilePos size = this.innerAreaBox.getSize();
        return Math.max(size.getX(), Math.max(size.getY(), size.getZ()));
    }

    public boolean isRectangle() {
        TilePos size = innerAreaBox.getSize();
        return size.getX() * size.getY() * size.getZ() == area.size();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BlockPortalShape that = (BlockPortalShape) o;
        return area.equals(that.area) &&
            axis == that.axis;
    }

    @Override
    public int hashCode() {
        return Objects.hash(area, axis);
    }
}
