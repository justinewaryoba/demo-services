package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.BranchBaseComponent;
import com.nmb.bancassurance.customers.dtos.request.BranchBatchItemRequest;
import com.nmb.bancassurance.customers.dtos.request.BranchBatchRequest;
import com.nmb.bancassurance.customers.models.Branch;
import com.nmb.bancassurance.customers.repository.BranchEmailRepository;
import com.nmb.bancassurance.customers.repository.BranchRepository;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BranchServiceImplTest {

    @Mock
    private BranchBaseComponent branchBaseComponent;

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private BranchEmailRepository branchEmailRepository;

    @Mock
    private BaseServiceComponent baseServiceComponent;

    private BranchServiceImpl branchService;

    @BeforeEach
    void setUp() {
        when(branchBaseComponent.getBranchRepository()).thenReturn(branchRepository);
        when(branchBaseComponent.getBranchEmailRepository()).thenReturn(branchEmailRepository);
        when(branchBaseComponent.getBaseServiceComponent()).thenReturn(baseServiceComponent);
        branchService = new BranchServiceImpl(branchBaseComponent);
    }

    @Test
    @SuppressWarnings("unchecked")
    void createBranchesCreatesOnlyMissingCodesWithoutUpdatingExistingBranches() {
        Branch existing = Branch.builder().code("101").name("Head Office").build();
        when(branchRepository.findAllByNormalizedCodeIn(Set.of("101", "151")))
                .thenReturn(List.of(existing));

        var response = branchService.createBranches(request(
                new BranchBatchItemRequest("101", "NMB Branch 101"),
                new BranchBatchItemRequest(" 151 ", " NMB Branch 151 ")));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        ArgumentCaptor<List<Branch>> captor = ArgumentCaptor.forClass(List.class);
        verify(branchRepository).saveAllAndFlush(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals("151", captor.getValue().getFirst().getCode());
        assertEquals("NMB Branch 151", captor.getValue().getFirst().getName());
        assertNull(captor.getValue().getFirst().getRegion());
        assertNull(captor.getValue().getFirst().getDistrict());
        assertEquals("Head Office", existing.getName());
    }

    @Test
    @SuppressWarnings("unchecked")
    void createBranchesDeduplicatesIdenticalNormalizedCodes() {
        when(branchRepository.findAllByNormalizedCodeIn(Set.of("151")))
                .thenReturn(List.of());

        var response = branchService.createBranches(request(
                new BranchBatchItemRequest("151", "NMB Branch 151"),
                new BranchBatchItemRequest(" 151 ", "NMB Branch 151")));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        ArgumentCaptor<List<Branch>> captor = ArgumentCaptor.forClass(List.class);
        verify(branchRepository).saveAllAndFlush(captor.capture());
        assertEquals(1, captor.getValue().size());
    }

    @Test
    void createBranchesRejectsConflictingNamesForOneCode() {
        var response = branchService.createBranches(request(
                new BranchBatchItemRequest("151", "NMB Branch 151"),
                new BranchBatchItemRequest("151", "Different Branch")));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(branchRepository, never()).findAllByNormalizedCodeIn(Set.of("151"));
        verify(branchRepository, never()).saveAllAndFlush(org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void getAllBranchesOrdersResultsAlphabeticallyByName() {
        when(branchRepository.findAll(anyString(), anyBoolean(), any(Pageable.class)))
                .thenReturn(Page.empty());

        branchService.getAllBranches(new MockHttpServletRequest());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(branchRepository).findAll(anyString(), anyBoolean(), pageableCaptor.capture());
        Sort.Order nameOrder = pageableCaptor.getValue().getSort().getOrderFor("name");
        Sort.Order idOrder = pageableCaptor.getValue().getSort().getOrderFor("id");

        assertNotNull(nameOrder);
        assertEquals(Sort.Direction.ASC, nameOrder.getDirection());
        assertTrue(nameOrder.isIgnoreCase());
        assertNotNull(idOrder);
        assertEquals(Sort.Direction.ASC, idOrder.getDirection());
    }

    private static BranchBatchRequest request(BranchBatchItemRequest... branches) {
        return new BranchBatchRequest(List.of(branches));
    }
}
