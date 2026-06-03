package emu.grasscutter.server.packet.send;

import com.google.protobuf.CodedOutputStream;
import com.google.protobuf.WireFormat;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

public class PacketReliquaryUpgradeRsp extends BasePacket {
    public PacketReliquaryUpgradeRsp(
            GameItem relic,
            int rate,
            int oldLevel,
            List<Integer> oldAppendPropIdList
    ) {
        super(getReliquaryUpgradeRspOpcode());

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CodedOutputStream output = CodedOutputStream.newInstance(baos);

            // 5.0 all-in-one.proto candidate:
            // CmdId: 20217
            // uint32 cur_level = 1;
            // uint32 old_level = 2;
            // int32 retcode = 7;
            // uint64 target_reliquary_guid = 8;
            // uint32 power_up_rate = 10;
            // repeated uint32 append list = 13;
            // repeated uint32 append list = 15;

            output.writeUInt32(1, relic.getLevel());
            output.writeUInt32(2, oldLevel);
            output.writeInt32(7, 0); // retcode success
            output.writeUInt64(8, relic.getGuid());
            output.writeUInt32(10, rate);

            // First guess: field 13 = cur append props, field 15 = old append props.
            writePackedUInt32List(output, 13, relic.getAppendPropIdList());
            writePackedUInt32List(output, 15, oldAppendPropIdList);

            output.flush();

            this.setData(baos.toByteArray());

            Grasscutter.getLogger().warn(
                    "RELIQUARY UPGRADE RSP 5.0 MANUAL: opcode={}, target={}, oldLevel={}, curLevel={}, rate={}, oldAppend={}, curAppend={}",
                    getReliquaryUpgradeRspOpcode(),
                    relic.getGuid(),
                    oldLevel,
                    relic.getLevel(),
                    rate,
                    oldAppendPropIdList,
                    relic.getAppendPropIdList()
            );
        } catch (IOException e) {
            throw new RuntimeException("Failed to encode ReliquaryUpgradeRsp 5.0 manually", e);
        }
    }

    private static int getReliquaryUpgradeRspOpcode() {
        return Integer.getInteger(
                "gc.reliquaryUpgradeRspOpcode",
                PacketOpcodes.ReliquaryUpgradeRsp
        );
    }

    private static void writePackedUInt32List(
            CodedOutputStream output,
            int fieldNumber,
            List<Integer> values
    ) throws IOException {
        if (values == null || values.isEmpty()) {
            return;
        }

        int size = 0;
        for (int value : values) {
            size += CodedOutputStream.computeUInt32SizeNoTag(value);
        }

        output.writeTag(fieldNumber, WireFormat.WIRETYPE_LENGTH_DELIMITED);
        output.writeUInt32NoTag(size);

        for (int value : values) {
            output.writeUInt32NoTag(value);
        }
    }
}