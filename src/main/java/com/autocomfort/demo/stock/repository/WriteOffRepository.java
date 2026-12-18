package com.autocomfort.demo.stock.repository;

import java.util.List;
import java.util.Optional;

import com.autocomfort.demo.stock.domain.WriteOff;
import com.autocomfort.demo.stock.domain.WriteOffItem;
import com.autocomfort.demo.stock.domain.WriteOffReason;

public interface WriteOffRepository {

    Long insertHeader(WriteOffReason reason, Long postedBy);

    void insertItem(WriteOffItem item);

    Optional<WriteOff> findById(Long id);

    List<WriteOffItem> findItems(Long writeOffId);
}
