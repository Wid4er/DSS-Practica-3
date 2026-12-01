package com.ejemplo.practica1.repository;
import com.ejemplo.practica1.model.Store;
import org.springframework.data.jpa.repository.JpaRepository;
public interface StoreRepo extends JpaRepository<Store, Long> { }
