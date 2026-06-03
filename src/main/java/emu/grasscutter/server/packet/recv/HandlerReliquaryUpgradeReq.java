package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.ReliquaryUpgradeReqOuterClass.ReliquaryUpgradeReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.Grasscutter;
import com.google.protobuf.ByteString;
import com.google.protobuf.CodedInputStream;
import com.google.protobuf.UnknownFieldSet;
import emu.grasscutter.net.proto.ItemParamOuterClass.ItemParam;
import java.util.ArrayList;


@Opcodes(PacketOpcodes.ReliquaryUpgradeReq)
public class HandlerReliquaryUpgradeReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
		Grasscutter.getLogger().warn(
				"RELIC HANDLER HIT: payloadLength={}",
				payload.length
		);
		
        ReliquaryUpgradeReq req = ReliquaryUpgradeReq.parseFrom(payload);
		
		var foodRelics = new ArrayList<Long>(req.getFoodReliquaryGuidListList());

		var unknownField2 = req.getUnknownFields().getField(2);
		for (ByteString bytes : unknownField2.getLengthDelimitedList()) {
			CodedInputStream input = bytes.newCodedInput();

			while (!input.isAtEnd()) {
				long guid = input.readUInt64();
				foodRelics.add(guid);
			}
		}
		
		Grasscutter.getLogger().warn(
				"RELIC HANDLER FALLBACK: decoded foodRelics={}",
				foodRelics
		);

		Grasscutter.getLogger().warn(
				"RELIC HANDLER PARSED: target={}, foodRelics={}, itemParams={}, unknownFields={}",
				req.getTargetReliquaryGuid(),
				req.getFoodReliquaryGuidListCount(),
				req.getItemParamListCount(),
				req.getUnknownFields()
		);
		
		var itemParams = new ArrayList<ItemParam>(req.getItemParamListList());

		var unknownField12 = req.getUnknownFields().getField(12);
		for (ByteString bytes : unknownField12.getLengthDelimitedList()) {
			try {
				ItemParam parsed = ItemParam.parseFrom(bytes);

				if (parsed.getItemId() > 0 && parsed.getCount() > 0) {
					itemParams.add(parsed);
					continue;
				}
			} catch (Exception ignored) {
				// Fall through to manual parse below.
			}

			try {
				var unknownItemParam = UnknownFieldSet.parseFrom(bytes);

				int itemId =
						unknownItemParam.getField(1).getVarintList().isEmpty()
								? 0
								: unknownItemParam.getField(1).getVarintList().get(0).intValue();

				int count =
						unknownItemParam.getField(2).getVarintList().isEmpty()
								? 0
								: unknownItemParam.getField(2).getVarintList().get(0).intValue();

				if (itemId > 0 && count > 0) {
					itemParams.add(
							ItemParam.newBuilder()
									.setItemId(itemId)
									.setCount(count)
									.build()
					);
				}
			} catch (Exception e) {
				Grasscutter.getLogger().warn("RELIC HANDLER FALLBACK: failed to decode itemParam field 12", e);
			}
		}

		Grasscutter.getLogger().warn(
				"RELIC HANDLER FALLBACK: decoded foodRelics={}, decoded itemParams={}",
				foodRelics,
				itemParams
		);

        session
                .getServer()
                .getInventorySystem()
                .upgradeRelic(
                        session.getPlayer(),
                        req.getTargetReliquaryGuid(),
                        req.getFoodReliquaryGuidListList(),
                        req.getItemParamListList());
    }
}
